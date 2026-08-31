import type { Response } from 'express';

/**
 * Every AURA endpoint responds with one of these two shapes. Consistency
 * here means the Android client can write one response-parsing path
 * instead of one per endpoint. Errors already have a home in
 * middleware/errorHandler.ts (ApiError) — these are the success-side
 * helpers, used from Phase 4 onward once real routes exist.
 */
export function sendOk<T>(res: Response, data: T, statusCode = 200): void {
  res.status(statusCode).json({ data });
}

export function sendCreated<T>(res: Response, data: T): void {
  sendOk(res, data, 201);
}

export function sendNoContent(res: Response): void {
  res.status(204).send();
}
