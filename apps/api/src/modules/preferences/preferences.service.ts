import { AppError } from "../../shared/errors/app-error";
import { toPublicPreferences } from "../../shared/types/user";
import { isValidTimeZone } from "../../shared/utils/timezone";
import { programmingLanguagesRepository } from "../programming-languages/programming-languages.repository";
import type { UpdatePreferencesInput } from "./preferences.schema";
import { preferencesRepository } from "./preferences.repository";

export const preferencesService = {
  async get(userId: string) {
    const preferences = await preferencesRepository.findByUserId(userId);
    if (!preferences) {
      throw new AppError(404, "NOT_FOUND", "Preferences not found");
    }
    return toPublicPreferences(preferences);
  },

  async update(userId: string, input: UpdatePreferencesInput) {
    if (input.timezone !== undefined && !isValidTimeZone(input.timezone)) {
      throw new AppError(400, "VALIDATION_ERROR", "The timezone is not valid");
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

    const existing = await preferencesRepository.findByUserId(userId);
    const reminderEnabled = input.reminderEnabled ?? existing?.reminderEnabled ?? false;
    const reminderTime =
      input.reminderTime !== undefined ? input.reminderTime : (existing?.reminderTime ?? null);

    if (reminderEnabled && !reminderTime) {
      throw new AppError(
        400,
        "VALIDATION_ERROR",
        "reminderTime is required when reminders are enabled",
      );
    }

    const preferences = await preferencesRepository.upsert(userId, input);
    return toPublicPreferences(preferences);
  },
};
