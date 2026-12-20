import { AppError } from "../../shared/errors/app-error";
import { toPublicUser } from "../../shared/types/user";
import { programmingLanguagesRepository } from "../programming-languages/programming-languages.repository";
import type { UpdateProfileInput } from "./users.schema";
import { usersRepository } from "./users.repository";

export const usersService = {
  async getMe(userId: string) {
    const user = await usersRepository.findById(userId);
    if (!user) {
      throw new AppError(404, "NOT_FOUND", "User not found");
    }
    return toPublicUser(user);
  },

  async updateMe(userId: string, input: UpdateProfileInput) {
    const existing = await usersRepository.findById(userId);
    if (!existing) {
      throw new AppError(404, "NOT_FOUND", "User not found");
    }

    if (input.preferredLanguageId) {
      const language = await programmingLanguagesRepository.findActiveById(
        input.preferredLanguageId,
      );
      if (!language) {
        throw new AppError(
          400,
          "INVALID_LANGUAGE",
          "The selected programming language is not available",
        );
      }
    }

    const user = await usersRepository.updateProfile(userId, input);
    return toPublicUser(user);
  },
};
