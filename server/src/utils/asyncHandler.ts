import type { NextFunction, Request, Response } from 'express';

/**
 * Wraps an async Express route handler so a thrown/rejected error is passed
 * to next() automatically instead of crashing the process or requiring
 * every handler to write its own try/catch. Every route from Phase 4
 * onward (auth, songs, admin, ...) uses this:
 *
 *   router.get('/songs/:id', asyncHandler(async (req, res) => { ... }))
 */
export function asyncHandler<T = unknown>(
  fn: (req: Request, res: Response, next: NextFunction) => Promise<T>,
) {
  return (req: Request, res: Response, next: NextFunction): void => {
    fn(req, res, next).catch(next);
  };
}
