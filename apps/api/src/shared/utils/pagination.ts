import { z } from "zod";
import { AppError } from "../errors/app-error";

const paginationSchema = z.object({
  page: z.coerce.number().int().min(1).default(1),
  limit: z.coerce.number().int().min(1).max(50).default(20),
});

export interface Pagination {
  page: number;
  limit: number;
  skip: number;
  take: number;
}

export function parsePagination(query: unknown): Pagination {
  const parsed = paginationSchema.safeParse(query);
  if (!parsed.success) {
    throw new AppError(400, "VALIDATION_ERROR", "The pagination parameters are invalid");
  }

  return {
    page: parsed.data.page,
    limit: parsed.data.limit,
    skip: (parsed.data.page - 1) * parsed.data.limit,
    take: parsed.data.limit,
  };
}

export function paginated<T>(items: T[], total: number, pagination: Pagination) {
  return {
    items,
    pagination: {
      page: pagination.page,
      limit: pagination.limit,
      total,
      totalPages: Math.ceil(total / pagination.limit),
    },
  };
}
