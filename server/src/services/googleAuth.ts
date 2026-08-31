import { OAuth2Client } from 'google-auth-library';
import { env } from '../config/env.js';
import { ApiError } from '../middleware/errorHandler.js';

const client = env.GOOGLE_OAUTH_CLIENT_ID ? new OAuth2Client(env.GOOGLE_OAUTH_CLIENT_ID) : null;

export interface GoogleProfile {
  googleId: string;
  email: string;
  displayName: string;
}

/**
 * Verifies a Google ID token server-side against Google's public keys —
 * Section 7 of the spec: never trust a client-asserted email. The Android
 * app only ever sends the raw ID token from Google Sign-In; this is the
 * only place that decides whether it's genuine.
 */
export async function verifyGoogleIdToken(idToken: string): Promise<GoogleProfile> {
  if (!client) {
    throw new ApiError(
      501,
      'Google sign-in is not configured on this server',
      'GOOGLE_NOT_CONFIGURED',
    );
  }

  let payload;
  try {
    const ticket = await client.verifyIdToken({ idToken, audience: env.GOOGLE_OAUTH_CLIENT_ID });
    payload = ticket.getPayload();
  } catch {
    throw new ApiError(401, 'Invalid Google ID token', 'INVALID_GOOGLE_TOKEN');
  }

  if (!payload?.sub || !payload.email) {
    throw new ApiError(401, 'Invalid Google ID token payload', 'INVALID_GOOGLE_TOKEN');
  }

  return {
    googleId: payload.sub,
    email: payload.email,
    displayName: payload.name ?? payload.email,
  };
}
