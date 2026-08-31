import { Router } from 'express';
import { eq } from 'drizzle-orm';
import { z } from 'zod';
import { db } from '../../../db/client.js';
import { users } from '../../../db/schema.js';
import { authGuard } from '../../../middleware/auth.js';
import { ApiError } from '../../../middleware/errorHandler.js';
import { asyncHandler } from '../../../utils/asyncHandler.js';
import { sendNoContent, sendOk } from '../../../utils/respond.js';

export const usersRouter = Router();

// Every route below requires a valid access token — nothing here trusts a
// client-supplied user ID, only req.user set by authGuard.
usersRouter.use(authGuard);

function toPublicUser(user: typeof users.$inferSelect) {
  return { id: user.id, email: user.email, displayName: user.displayName, role: user.role };
}

usersRouter.get(
  '/me',
  asyncHandler(async (req, res) => {
    const [user] = await db.select().from(users).where(eq(users.id, req.user!.id));
    if (!user) throw new ApiError(404, 'User not found', 'NOT_FOUND');
    sendOk(res, toPublicUser(user));
  }),
);

const updateMeSchema = z.object({
  displayName: z.string().min(1).max(100).optional(),
});

usersRouter.patch(
  '/me',
  asyncHandler(async (req, res) => {
    const body = updateMeSchema.parse(req.body);
    const [user] = await db
      .update(users)
      .set({ ...body, updatedAt: new Date() })
      .where(eq(users.id, req.user!.id))
      .returning();
    if (!user) throw new ApiError(404, 'User not found', 'NOT_FOUND');
    sendOk(res, toPublicUser(user));
  }),
);

usersRouter.delete(
  '/me',
  asyncHandler(async (req, res) => {
    await db.delete(users).where(eq(users.id, req.user!.id));
    sendNoContent(res);
  }),
);
