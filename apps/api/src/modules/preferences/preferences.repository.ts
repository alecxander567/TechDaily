import type { ChallengeDifficulty, ExperienceLevel } from "@prisma/client";
import { prisma } from "../../database/prisma";

export interface PreferenceUpdate {
  experienceLevel?: ExperienceLevel;
  preferredLanguageId?: string | null;
  challengeDifficulty?: ChallengeDifficulty;
  reminderEnabled?: boolean;
  reminderTime?: string | null;
  timezone?: string;
}

const preferenceInclude = { preferredLanguage: true } as const;

export const preferencesRepository = {
  findByUserId(userId: string) {
    return prisma.userPreference.findUnique({
      where: { userId },
      include: preferenceInclude,
    });
  },

  upsert(userId: string, data: PreferenceUpdate) {
    return prisma.userPreference.upsert({
      where: { userId },
      update: data,
      create: { userId, ...data },
      include: preferenceInclude,
    });
  },
};
