import type { NextFunction, Request, Response } from 'express';
import { verifyAccessToken } from '../utils/tokens.js';
import { ApiError } from './errorHandler.js';

declare global {
  // eslint-disable-next-line @typescript-eslint/no-namespace
  namespace Express {
    interface Request {
      user?: { id: string; role: 'USER' | 'ADMIN' };
    }
  }
}

/**
 * Verifies the Bearer access token and attaches { id, role } to req.user.
 * Every route under /api/v1/users, /api/v1/playlists, etc. uses this —
 * nothing protected trusts a client-supplied user ID.
 */
export function authGuard(req: Request, _res: Response, next: NextFunction): void {
  let token: string | undefined;

  const header = req.headers.authorization;
  if (header?.startsWith('Bearer ')) {
    token = header.slice('Bearer '.length);
  } else if (typeof req.query.token === 'string' && req.query.token.length > 0) {
    token = req.query.token;
  }

  if (!token) {
    next(new ApiError(401, 'Missing or malformed Authorization header or token param', 'UNAUTHORIZED'));
    return;
  }

  try {
    const payload = verifyAccessToken(token);
    req.user = { id: payload.sub, role: payload.role };
    next();
  } catch {
    next(new ApiError(401, 'Invalid or expired access token', 'UNAUTHORIZED'));
  }
}

/**
 * Checks the role embedded in the already-verified access token. This is a
 * fast first check, not the full story — Section G of the architecture doc
 * requires admin WRITE routes (Phase 16) to re-check the role against the
 * database too, since a token issued minutes ago could be stale if an
 * admin's role was just revoked. This guard alone is sufficient for reads;
 * Phase 16's admin write routes layer a DB check on top of it.
 */
export function roleGuard(role: 'ADMIN') {
  return (req: Request, _res: Response, next: NextFunction): void => {
    if (req.user?.role !== role) {
      next(new ApiError(403, 'Insufficient permissions', 'FORBIDDEN'));
      return;
    }
    next();
  };
}
