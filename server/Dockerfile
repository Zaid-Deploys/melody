# Stage 1: Build stage
FROM node:20-alpine AS builder

WORKDIR /app

COPY package*.json ./
RUN npm ci

COPY tsconfig.json ./
COPY src ./src

RUN npm run build

# Stage 2: Production runtime stage
FROM node:20-alpine AS runner

WORKDIR /app

ENV NODE_ENV=production

# Install curl for Docker health check
RUN apk add --no-cache curl

# Security: Create non-root user
RUN addgroup -g 1001 -S nodejs && \
    adduser -S aura -u 1001 -G nodejs

COPY package*.json ./
RUN npm ci --only=production && npm cache clean --force

COPY --from=builder /app/dist ./dist
COPY drizzle ./drizzle

# Create storage directories for local fallback storage if used
RUN mkdir -p /app/storage /app/local-music-storage && \
    chown -R aura:nodejs /app/storage /app/local-music-storage

USER aura

EXPOSE 4000

HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
  CMD curl -f http://localhost:4000/health || exit 1

CMD ["node", "dist/index.js"]
