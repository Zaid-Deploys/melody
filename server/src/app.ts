import express from 'express';
import cors from 'cors';
import helmet from 'helmet';
import rateLimit from 'express-rate-limit';
import { env } from './config/env.js';
import { healthRouter } from './api/health.js';
import { v1Router } from './api/v1/router.js';
import { requestLogger } from './middleware/requestLogger.js';
import { errorHandler, notFoundHandler } from './middleware/errorHandler.js';

export const app = express();

app.use(
  helmet({
    contentSecurityPolicy: {
      directives: {
        defaultSrc: ["'self'"],
        scriptSrc: ["'self'"],
        styleSrc: ["'self'", "'unsafe-inline'"],
        imgSrc: ["'self'", 'data:', 'blob:', 'https:'],
        mediaSrc: ["'self'", 'blob:', 'https:'],
        connectSrc: ["'self'", 'https:'],
      },
    },
    referrerPolicy: { policy: 'strict-origin-when-cross-origin' },
    hsts: { maxAge: 31536000, includeSubDomains: true },
  }),
);
app.use(
  cors({
    // Empty ALLOWED_ORIGINS (the default, since Android doesn't send an
    // Origin header) means no browser origin is allowed cross-origin —
    // that's intentional until a web client exists.
    origin: env.ALLOWED_ORIGINS.length > 0 ? env.ALLOWED_ORIGINS : false,
  }),
);
app.use(express.json({ limit: '2mb' }));
app.use(requestLogger);

// Blunt, global rate limit for now. Auth-specific, stricter limits get
// their own limiter in Phase 4 when /api/v1/auth/* lands.
app.use(
  rateLimit({
    windowMs: 15 * 60 * 1000,
    limit: 300,
    standardHeaders: true,
    legacyHeaders: false,
  }),
);

// Mounted directly (not under /api/v1) so infra/uptime checks don't need to know the API version.
app.use(healthRouter);

app.use('/api/v1', v1Router);

app.use(notFoundHandler);
app.use(errorHandler);
