import { Router } from 'express';
import rateLimit from 'express-rate-limit';
import { eq } from 'drizzle-orm';
import { db } from '../../../db/client.js';
import { users, refreshTokens } from '../../../db/schema.js';
import { asyncHandler } from '../../../utils/asyncHandler.js';
import { sendCreated, sendNoContent, sendOk } from '../../../utils/respond.js';
import { ApiError } from '../../../middleware/errorHandler.js';
import { hashPassword, verifyPassword } from '../../../utils/password.js';
import { generateRefreshToken, hashRefreshToken, signAccessToken } from '../../../utils/tokens.js';
import { verifyGoogleIdToken } from '../../../services/googleAuth.js';
import { googleAuthSchema, loginSchema, refreshSchema, registerSchema } from './schemas.js';

export const authRouter = Router();

// Stricter than the app-wide limiter (Section 31/8 of the spec) — brute
// forcing credentials shouldn't get the same 300-per-15-min budget as
// browsing the catalog.
authRouter.use(
  rateLimit({
    windowMs: 15 * 60 * 1000,
    limit: 20,
    standardHeaders: true,
    legacyHeaders: false,
  }),
);

type UserRow = typeof users.$inferSelect;

function toPublicUser(user: UserRow) {
  return { id: user.id, email: user.email, displayName: user.displayName, role: user.role };
}

async function issueTokens(userId: string, role: 'USER' | 'ADMIN') {
  const accessToken = signAccessToken({ sub: userId, role });
  const { token: refreshToken, hash, expiresAt } = generateRefreshToken();
  await db.insert(refreshTokens).values({ userId, tokenHash: hash, expiresAt });
  return { accessToken, refreshToken };
}

authRouter.post(
  '/register',
  asyncHandler(async (req, res) => {
    const body = registerSchema.parse(req.body);

    const existing = await db.select().from(users).where(eq(users.email, body.email));
    if (existing.length > 0) {
      throw new ApiError(409, 'An account with this email already exists', 'EMAIL_TAKEN');
    }

    const passwordHash = await hashPassword(body.password);
    const [user] = await db
      .insert(users)
      .values({ email: body.email, passwordHash, displayName: body.displayName })
      .returning();
    if (!user) throw new ApiError(500, 'Failed to create user', 'INTERNAL_ERROR');

    const tokens = await issueTokens(user.id, user.role);
    sendCreated(res, { user: toPublicUser(user), ...tokens });
  }),
);

authRouter.post(
  '/login',
  asyncHandler(async (req, res) => {
    const body = loginSchema.parse(req.body);

    const [user] = await db.select().from(users).where(eq(users.email, body.email));
    if (!user || !user.passwordHash) {
      // Same message whether the email doesn't exist or the password is
      // wrong — never reveal which one it was.
      throw new ApiError(401, 'Invalid email or password', 'INVALID_CREDENTIALS');
    }

    const valid = await verifyPassword(user.passwordHash, body.password);
    if (!valid) {
      throw new ApiError(401, 'Invalid email or password', 'INVALID_CREDENTIALS');
    }

    // Rehash with current (lighter) parameters so future logins stay fast
    // on small instances; old hashes carry heavier cost in the hash itself.
    if (!user.passwordHash.includes('m=19456')) {
      const upgraded = await hashPassword(body.password);
      await db.update(users).set({ passwordHash: upgraded, updatedAt: new Date() }).where(eq(users.id, user.id));
    }

    const tokens = await issueTokens(user.id, user.role);
    sendOk(res, { user: toPublicUser(user), ...tokens });
  }),
);

authRouter.post(
  '/google',
  asyncHandler(async (req, res) => {
    const body = googleAuthSchema.parse(req.body);
    const profile = await verifyGoogleIdToken(body.idToken);

    let [user] = await db.select().from(users).where(eq(users.googleId, profile.googleId));

    if (!user) {
      // Link to an existing email/password account with the same email
      // rather than creating a duplicate user.
      const [existingByEmail] = await db.select().from(users).where(eq(users.email, profile.email));
      if (existingByEmail) {
        const [updated] = await db
          .update(users)
          .set({ googleId: profile.googleId, updatedAt: new Date() })
          .where(eq(users.id, existingByEmail.id))
          .returning();
        if (!updated) throw new ApiError(500, 'Failed to link Google account', 'INTERNAL_ERROR');
        user = updated;
      } else {
        const [created] = await db
          .insert(users)
          .values({ email: profile.email, googleId: profile.googleId, displayName: profile.displayName })
          .returning();
        if (!created) throw new ApiError(500, 'Failed to create user', 'INTERNAL_ERROR');
        user = created;
      }
    }

    const tokens = await issueTokens(user.id, user.role);
    sendOk(res, { user: toPublicUser(user), ...tokens });
  }),
);

authRouter.post(
  '/refresh',
  asyncHandler(async (req, res) => {
    const body = refreshSchema.parse(req.body);
    const hash = hashRefreshToken(body.refreshToken);

    const [record] = await db.select().from(refreshTokens).where(eq(refreshTokens.tokenHash, hash));
    if (!record || record.revokedAt || record.expiresAt < new Date()) {
      throw new ApiError(401, 'Invalid or expired refresh token', 'INVALID_REFRESH_TOKEN');
    }

    // Rotate: revoke the presented token and issue a new one. This makes
    // reuse of a stolen refresh token detectable (it'll already be revoked)
    // rather than silently accepted forever.
    await db.update(refreshTokens).set({ revokedAt: new Date() }).where(eq(refreshTokens.id, record.id));

    const [user] = await db.select().from(users).where(eq(users.id, record.userId));
    if (!user) {
      throw new ApiError(401, 'User no longer exists', 'INVALID_REFRESH_TOKEN');
    }

    const tokens = await issueTokens(user.id, user.role);
    sendOk(res, tokens);
  }),
);

authRouter.post(
  '/logout',
  asyncHandler(async (req, res) => {
    const body = refreshSchema.parse(req.body);
    const hash = hashRefreshToken(body.refreshToken);
    await db.update(refreshTokens).set({ revokedAt: new Date() }).where(eq(refreshTokens.tokenHash, hash));
    sendNoContent(res);
  }),
);
