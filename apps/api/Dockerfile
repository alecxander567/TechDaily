# TechDaily API. Build from apps/api:
#   docker build -t techdaily-api .
# The same image runs the API, the daily worker, and the scheduler by overriding
# the command:
#   docker run ... techdaily-api node dist/jobs/daily-content.job.js
#   docker run ... techdaily-api node dist/jobs/scheduler.job.js

FROM node:22-bookworm-slim AS base
WORKDIR /app

# Prisma needs OpenSSL at runtime.
RUN apt-get update \
    && apt-get install -y --no-install-recommends openssl ca-certificates \
    && rm -rf /var/lib/apt/lists/*

# Production dependencies. argon2 is a native module: without a matching
# prebuilt binary it compiles with node-gyp, which needs Python and a toolchain.
FROM base AS prod-deps
ENV PRISMA_SKIP_POSTINSTALL_GENERATE=true
RUN apt-get update \
    && apt-get install -y --no-install-recommends python3 make g++ \
    && rm -rf /var/lib/apt/lists/*
COPY package.json package-lock.json ./
RUN npm ci --omit=dev

# Full dependencies, then compile TypeScript with the PostgreSQL Prisma client.
FROM base AS build
RUN apt-get update \
    && apt-get install -y --no-install-recommends python3 make g++ \
    && rm -rf /var/lib/apt/lists/*
COPY package.json package-lock.json ./
RUN npm ci
COPY tsconfig.json tsconfig.build.json ./
COPY prisma ./prisma
COPY scripts ./scripts
COPY src ./src
RUN npm run build:production

FROM base AS runtime
ENV NODE_ENV=production

COPY --from=prod-deps /app/node_modules ./node_modules
COPY --from=build /app/node_modules/.prisma ./node_modules/.prisma
COPY --from=build /app/dist ./dist
COPY --from=build /app/prisma ./prisma
COPY package.json package-lock.json ./

EXPOSE 3000
CMD ["node", "dist/server.js"]
