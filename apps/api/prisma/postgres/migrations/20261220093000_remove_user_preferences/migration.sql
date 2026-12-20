-- DropForeignKey
ALTER TABLE "user_preferences" DROP CONSTRAINT "user_preferences_preferred_language_id_fkey";

-- DropForeignKey
ALTER TABLE "user_preferences" DROP CONSTRAINT "user_preferences_user_id_fkey";

-- DropTable
DROP TABLE "user_preferences";

-- DropEnum
DROP TYPE "ExperienceLevel";
