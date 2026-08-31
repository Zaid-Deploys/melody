import { Router } from 'express';
import { env } from '../config/env.js';

export const healthRouter = Router();

healthRouter.get('/health', (_req, res) => {
  res.status(200).json({
    status: 'ok',
    storageProvider: env.STORAGE_PROVIDER,
    env: env.NODE_ENV,
    time: new Date().toISOString(),
  });
});
