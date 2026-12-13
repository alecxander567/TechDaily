import type { Prisma } from "@prisma/client";

export type PreferenceWithLanguage = Prisma.UserPreferenceGetPayload<{
  include: { preferredLanguage: true };
}>;

export type UserWithPreferences = Prisma.UserGetPayload<{
  include: { preferences: { include: { preferredLanguage: true } } };
}>;

export function toPublicPreferences(preferences: PreferenceWithLanguage | null) {
  if (!preferences) {
    return null;
  }

  return {
    experienceLevel: preferences.experienceLevel,
    preferredLanguageId: preferences.preferredLanguageId,
    preferredLanguage: preferences.preferredLanguage
      ? {
          id: preferences.preferredLanguage.id,
          name: preferences.preferredLanguage.name,
          slug: preferences.preferredLanguage.slug,
        }
      : null,
    challengeDifficulty: preferences.challengeDifficulty,
    reminderEnabled: preferences.reminderEnabled,
    reminderTime: preferences.reminderTime,
    timezone: preferences.timezone,
  };
}

export function toPublicUser(user: UserWithPreferences) {
  return {
    id: user.id,
    email: user.email,
    displayName: user.displayName,
    role: user.role,
    createdAt: user.createdAt,
    updatedAt: user.updatedAt,
    preferences: toPublicPreferences(user.preferences),
  };
}

export type PublicUser = ReturnType<typeof toPublicUser>;
