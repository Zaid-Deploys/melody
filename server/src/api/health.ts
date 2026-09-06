import { Router } from 'express';
import { env } from '../config/env.js';

export const healthRouter = Router();

healthRouter.get('/health', (_req, res) => {
  res.status(200).json({
    status: 'ok',
    storageProvider: env.STORAGE_PROVIDER,
    awsBucket: env.AWS_S3_BUCKET ? `${env.AWS_S3_BUCKET.slice(0, 3)}...` : 'not set',
    awsKeysPresent: !!(env.AWS_ACCESS_KEY_ID && env.AWS_SECRET_ACCESS_KEY),
    env: env.NODE_ENV,
    time: new Date().toISOString(),
  });
});

healthRouter.get('/', (_req, res) => {
  res.status(200).json({
    name: 'AURA API Server',
    status: 'online',
    version: 'v1',
    health: '/health',
    time: new Date().toISOString(),
  });
});

