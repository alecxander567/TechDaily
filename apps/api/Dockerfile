# TechDaily API. Build from apps/api:
#   docker build -t techdaily-api .
# The same image runs the API, the daily worker, and the scheduler by overriding
# the command:
#   docker run ... techdaily-api node dist/jobs/daily-content.job.js
#   docker run ... techdaily-api node dist/jobs/scheduler.job.js

FROM node:20-bookworm-slim AS deps
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci

FROM deps AS build
COPY tsconfig.json tsconfig.build.json ./
COPY prisma ./prisma
COPY scripts ./scripts
COPY src ./src
# Generates the PostgreSQL Prisma client: the deployed API talks to Neon, not
# to the local MySQL database.
RUN npm run build:production

FROM node:20-bookworm-slim AS runtime
ENV NODE_ENV=production
WORKDIR /app

# Prisma needs OpenSSL at runtime.
RUN apt-get update \
    && apt-get install -y --no-install-recommends openssl ca-certificates \
    && rm -rf /var/lib/apt/lists/*

COPY package.json package-lock.json ./
RUN npm ci --omit=dev && npm cache clean --force

COPY --from=build /app/dist ./dist
COPY --from=build /app/node_modules/.prisma ./node_modules/.prisma
COPY --from=build /app/node_modules/@prisma ./node_modules/@prisma
COPY --from=build /app/prisma ./prisma

EXPOSE 3000
CMD ["node", "dist/server.js"]
