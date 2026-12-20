import { Router } from "express";
import { prisma } from "../database/prisma";

export const healthRouter = Router();

// Liveness: the process is up. Used by the host to restart a hung container.
healthRouter.get("/", (_req, res) => {
  res.status(200).json({
    status: "ok",
    uptime: process.uptime(),
    timestamp: new Date().toISOString(),
  });
});

// Readiness: the API can serve traffic, including its database dependency.
// The host should keep traffic away while this returns 503.
healthRouter.get("/ready", async (_req, res) => {
  try {
    await prisma.$queryRaw`SELECT 1`;
    res.status(200).json({ status: "ready" });
  } catch {
    res.status(503).json({ status: "unavailable" });
  }
});
