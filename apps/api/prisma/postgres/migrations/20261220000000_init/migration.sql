-- CreateSchema
CREATE SCHEMA IF NOT EXISTS "public";

-- CreateEnum
CREATE TYPE "UserRole" AS ENUM ('USER', 'ADMIN');

-- CreateEnum
CREATE TYPE "ExperienceLevel" AS ENUM ('BEGINNER', 'INTERMEDIATE', 'ADVANCED');

-- CreateEnum
CREATE TYPE "ChallengeDifficulty" AS ENUM ('EASY', 'MEDIUM', 'HARD');

-- CreateEnum
CREATE TYPE "ChallengeStatus" AS ENUM ('DRAFT', 'PUBLISHED', 'ARCHIVED');

-- CreateEnum
CREATE TYPE "AttemptStatus" AS ENUM ('IN_PROGRESS', 'COMPLETED');

-- CreateEnum
CREATE TYPE "SolutionVerdict" AS ENUM ('CORRECT', 'INCORRECT');

-- CreateEnum
CREATE TYPE "InsightStatus" AS ENUM ('DRAFT', 'PUBLISHED', 'ARCHIVED');

-- CreateEnum
CREATE TYPE "ActivityType" AS ENUM ('CHALLENGE_COMPLETED', 'QUIZ_COMPLETED');

-- CreateEnum
CREATE TYPE "ContentType" AS ENUM ('CHALLENGE', 'INSIGHT', 'QUIZ');

-- CreateEnum
CREATE TYPE "GenerationStatus" AS ENUM ('STARTED', 'SUCCEEDED', 'FAILED');

-- CreateEnum
CREATE TYPE "ContentStatus" AS ENUM ('DRAFT', 'NEEDS_REVIEW', 'APPROVED', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED', 'REJECTED', 'FAILED');

-- CreateTable
CREATE TABLE "users" (
    "id" TEXT NOT NULL,
    "email" TEXT NOT NULL,
    "password_hash" TEXT NOT NULL,
    "display_name" TEXT NOT NULL,
    "role" "UserRole" NOT NULL DEFAULT 'USER',
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updated_at" TIMESTAMP(3) NOT NULL,

    CONSTRAINT "users_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "user_preferences" (
    "id" TEXT NOT NULL,
    "user_id" TEXT NOT NULL,
    "experience_level" "ExperienceLevel" NOT NULL DEFAULT 'BEGINNER',
    "preferred_language_id" TEXT,
    "challenge_difficulty" "ChallengeDifficulty" NOT NULL DEFAULT 'EASY',
    "reminder_enabled" BOOLEAN NOT NULL DEFAULT false,
    "reminder_time" TEXT,
    "timezone" TEXT NOT NULL DEFAULT 'UTC',
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updated_at" TIMESTAMP(3) NOT NULL,

    CONSTRAINT "user_preferences_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "programming_languages" (
    "id" TEXT NOT NULL,
    "name" TEXT NOT NULL,
    "slug" TEXT NOT NULL,
    "is_active" BOOLEAN NOT NULL DEFAULT true,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "programming_languages_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "refresh_tokens" (
    "id" TEXT NOT NULL,
    "user_id" TEXT NOT NULL,
    "token_hash" TEXT NOT NULL,
    "expires_at" TIMESTAMP(3) NOT NULL,
    "revoked_at" TIMESTAMP(3),
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "refresh_tokens_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "coding_challenges" (
    "id" TEXT NOT NULL,
    "title" TEXT NOT NULL,
    "description" TEXT NOT NULL,
    "difficulty" "ChallengeDifficulty" NOT NULL,
    "category" TEXT NOT NULL,
    "requirements" TEXT NOT NULL,
    "examples" TEXT NOT NULL,
    "reference_solution" TEXT NOT NULL,
    "status" "ChallengeStatus" NOT NULL DEFAULT 'DRAFT',
    "source_key" TEXT,
    "published_at" TIMESTAMP(3),
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updated_at" TIMESTAMP(3) NOT NULL,

    CONSTRAINT "coding_challenges_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "challenge_hints" (
    "id" TEXT NOT NULL,
    "challenge_id" TEXT NOT NULL,
    "content" TEXT NOT NULL,
    "sort_order" INTEGER NOT NULL,

    CONSTRAINT "challenge_hints_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "challenge_language_versions" (
    "id" TEXT NOT NULL,
    "challenge_id" TEXT NOT NULL,
    "language_id" TEXT NOT NULL,
    "starter_code" TEXT NOT NULL,
    "reference_solution" TEXT NOT NULL,

    CONSTRAINT "challenge_language_versions_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "user_challenge_attempts" (
    "id" TEXT NOT NULL,
    "user_id" TEXT NOT NULL,
    "challenge_id" TEXT NOT NULL,
    "language_id" TEXT NOT NULL,
    "solution_text" TEXT NOT NULL,
    "status" "AttemptStatus" NOT NULL DEFAULT 'IN_PROGRESS',
    "verdict" "SolutionVerdict",
    "review_feedback" TEXT,
    "reviewed_at" TIMESTAMP(3),
    "started_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "completed_at" TIMESTAMP(3),
    "updated_at" TIMESTAMP(3) NOT NULL,

    CONSTRAINT "user_challenge_attempts_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "daily_contents" (
    "id" TEXT NOT NULL,
    "content_date" DATE NOT NULL,
    "timezone_policy" TEXT NOT NULL,
    "challenge_id" TEXT,
    "insight_id" TEXT,
    "status" "ContentStatus" NOT NULL DEFAULT 'DRAFT',
    "published_at" TIMESTAMP(3),
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updated_at" TIMESTAMP(3) NOT NULL,

    CONSTRAINT "daily_contents_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "tech_categories" (
    "id" TEXT NOT NULL,
    "name" TEXT NOT NULL,
    "slug" TEXT NOT NULL,
    "description" TEXT,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "tech_categories_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "tech_insights" (
    "id" TEXT NOT NULL,
    "title" TEXT NOT NULL,
    "category_id" TEXT NOT NULL,
    "introduction" TEXT NOT NULL,
    "body" TEXT NOT NULL,
    "practical_example" TEXT NOT NULL,
    "real_world_application" TEXT NOT NULL,
    "key_takeaway" TEXT NOT NULL,
    "estimated_read_minutes" INTEGER NOT NULL,
    "status" "InsightStatus" NOT NULL DEFAULT 'DRAFT',
    "source_key" TEXT,
    "source_url" TEXT,
    "published_at" TIMESTAMP(3),
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updated_at" TIMESTAMP(3) NOT NULL,

    CONSTRAINT "tech_insights_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "bookmarks" (
    "id" TEXT NOT NULL,
    "user_id" TEXT NOT NULL,
    "insight_id" TEXT NOT NULL,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "bookmarks_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "tech_news_items" (
    "id" TEXT NOT NULL,
    "content_date" DATE NOT NULL,
    "hn_id" INTEGER NOT NULL,
    "rank" INTEGER NOT NULL,
    "title" TEXT NOT NULL,
    "url" TEXT,
    "image_url" TEXT,
    "author" TEXT NOT NULL,
    "score" INTEGER NOT NULL,
    "comments_count" INTEGER NOT NULL,
    "story_time" TIMESTAMP(3) NOT NULL,
    "fetched_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "tech_news_items_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "quiz_questions" (
    "id" TEXT NOT NULL,
    "insight_id" TEXT NOT NULL,
    "question_text" TEXT NOT NULL,
    "explanation" TEXT NOT NULL,
    "sort_order" INTEGER NOT NULL,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "quiz_questions_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "quiz_options" (
    "id" TEXT NOT NULL,
    "question_id" TEXT NOT NULL,
    "option_text" TEXT NOT NULL,
    "is_correct" BOOLEAN NOT NULL,
    "sort_order" INTEGER NOT NULL,

    CONSTRAINT "quiz_options_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "quiz_attempts" (
    "id" TEXT NOT NULL,
    "user_id" TEXT NOT NULL,
    "insight_id" TEXT NOT NULL,
    "score" INTEGER NOT NULL DEFAULT 0,
    "total_questions" INTEGER NOT NULL,
    "started_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "submitted_at" TIMESTAMP(3),

    CONSTRAINT "quiz_attempts_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "quiz_responses" (
    "id" TEXT NOT NULL,
    "quiz_attempt_id" TEXT NOT NULL,
    "question_id" TEXT NOT NULL,
    "selected_option_id" TEXT NOT NULL,
    "is_correct" BOOLEAN NOT NULL,

    CONSTRAINT "quiz_responses_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "daily_activities" (
    "id" TEXT NOT NULL,
    "user_id" TEXT NOT NULL,
    "activity_date" DATE NOT NULL,
    "activity_type" "ActivityType" NOT NULL,
    "reference_id" TEXT NOT NULL,
    "completed_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "daily_activities_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "content_generation_runs" (
    "id" TEXT NOT NULL,
    "content_date" DATE,
    "content_type" "ContentType" NOT NULL,
    "reference_id" TEXT,
    "provider" TEXT NOT NULL,
    "prompt_version" INTEGER NOT NULL,
    "status" "GenerationStatus" NOT NULL DEFAULT 'STARTED',
    "error_message" TEXT,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "completed_at" TIMESTAMP(3),

    CONSTRAINT "content_generation_runs_pkey" PRIMARY KEY ("id")
);

-- CreateIndex
CREATE UNIQUE INDEX "users_email_key" ON "users"("email");

-- CreateIndex
CREATE UNIQUE INDEX "user_preferences_user_id_key" ON "user_preferences"("user_id");

-- CreateIndex
CREATE UNIQUE INDEX "programming_languages_slug_key" ON "programming_languages"("slug");

-- CreateIndex
CREATE UNIQUE INDEX "refresh_tokens_token_hash_key" ON "refresh_tokens"("token_hash");

-- CreateIndex
CREATE INDEX "refresh_tokens_user_id_idx" ON "refresh_tokens"("user_id");

-- CreateIndex
CREATE UNIQUE INDEX "coding_challenges_source_key_key" ON "coding_challenges"("source_key");

-- CreateIndex
CREATE INDEX "coding_challenges_status_published_at_idx" ON "coding_challenges"("status", "published_at");

-- CreateIndex
CREATE UNIQUE INDEX "challenge_hints_challenge_id_sort_order_key" ON "challenge_hints"("challenge_id", "sort_order");

-- CreateIndex
CREATE UNIQUE INDEX "challenge_language_versions_challenge_id_language_id_key" ON "challenge_language_versions"("challenge_id", "language_id");

-- CreateIndex
CREATE INDEX "user_challenge_attempts_user_id_status_idx" ON "user_challenge_attempts"("user_id", "status");

-- CreateIndex
CREATE UNIQUE INDEX "user_challenge_attempts_user_id_challenge_id_language_id_key" ON "user_challenge_attempts"("user_id", "challenge_id", "language_id");

-- CreateIndex
CREATE INDEX "daily_contents_status_content_date_idx" ON "daily_contents"("status", "content_date");

-- CreateIndex
CREATE UNIQUE INDEX "daily_contents_content_date_key" ON "daily_contents"("content_date");

-- CreateIndex
CREATE UNIQUE INDEX "tech_categories_slug_key" ON "tech_categories"("slug");

-- CreateIndex
CREATE UNIQUE INDEX "tech_insights_source_key_key" ON "tech_insights"("source_key");

-- CreateIndex
CREATE INDEX "tech_insights_status_published_at_idx" ON "tech_insights"("status", "published_at");

-- CreateIndex
CREATE INDEX "tech_insights_category_id_idx" ON "tech_insights"("category_id");

-- CreateIndex
CREATE INDEX "bookmarks_user_id_created_at_idx" ON "bookmarks"("user_id", "created_at");

-- CreateIndex
CREATE UNIQUE INDEX "bookmarks_user_id_insight_id_key" ON "bookmarks"("user_id", "insight_id");

-- CreateIndex
CREATE INDEX "tech_news_items_content_date_rank_idx" ON "tech_news_items"("content_date", "rank");

-- CreateIndex
CREATE UNIQUE INDEX "tech_news_items_content_date_hn_id_key" ON "tech_news_items"("content_date", "hn_id");

-- CreateIndex
CREATE INDEX "quiz_questions_insight_id_idx" ON "quiz_questions"("insight_id");

-- CreateIndex
CREATE UNIQUE INDEX "quiz_questions_insight_id_sort_order_key" ON "quiz_questions"("insight_id", "sort_order");

-- CreateIndex
CREATE UNIQUE INDEX "quiz_options_question_id_sort_order_key" ON "quiz_options"("question_id", "sort_order");

-- CreateIndex
CREATE INDEX "quiz_attempts_user_id_insight_id_submitted_at_idx" ON "quiz_attempts"("user_id", "insight_id", "submitted_at");

-- CreateIndex
CREATE INDEX "quiz_responses_question_id_idx" ON "quiz_responses"("question_id");

-- CreateIndex
CREATE UNIQUE INDEX "quiz_responses_quiz_attempt_id_question_id_key" ON "quiz_responses"("quiz_attempt_id", "question_id");

-- CreateIndex
CREATE INDEX "daily_activities_user_id_activity_date_idx" ON "daily_activities"("user_id", "activity_date");

-- CreateIndex
CREATE UNIQUE INDEX "daily_activities_user_id_activity_type_reference_id_key" ON "daily_activities"("user_id", "activity_type", "reference_id");

-- CreateIndex
CREATE INDEX "content_generation_runs_content_type_status_idx" ON "content_generation_runs"("content_type", "status");

-- CreateIndex
CREATE INDEX "content_generation_runs_content_date_idx" ON "content_generation_runs"("content_date");

-- AddForeignKey
ALTER TABLE "user_preferences" ADD CONSTRAINT "user_preferences_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "user_preferences" ADD CONSTRAINT "user_preferences_preferred_language_id_fkey" FOREIGN KEY ("preferred_language_id") REFERENCES "programming_languages"("id") ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "refresh_tokens" ADD CONSTRAINT "refresh_tokens_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "challenge_hints" ADD CONSTRAINT "challenge_hints_challenge_id_fkey" FOREIGN KEY ("challenge_id") REFERENCES "coding_challenges"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "challenge_language_versions" ADD CONSTRAINT "challenge_language_versions_challenge_id_fkey" FOREIGN KEY ("challenge_id") REFERENCES "coding_challenges"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "challenge_language_versions" ADD CONSTRAINT "challenge_language_versions_language_id_fkey" FOREIGN KEY ("language_id") REFERENCES "programming_languages"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "user_challenge_attempts" ADD CONSTRAINT "user_challenge_attempts_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "user_challenge_attempts" ADD CONSTRAINT "user_challenge_attempts_challenge_id_fkey" FOREIGN KEY ("challenge_id") REFERENCES "coding_challenges"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "user_challenge_attempts" ADD CONSTRAINT "user_challenge_attempts_language_id_fkey" FOREIGN KEY ("language_id") REFERENCES "programming_languages"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "daily_contents" ADD CONSTRAINT "daily_contents_challenge_id_fkey" FOREIGN KEY ("challenge_id") REFERENCES "coding_challenges"("id") ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "daily_contents" ADD CONSTRAINT "daily_contents_insight_id_fkey" FOREIGN KEY ("insight_id") REFERENCES "tech_insights"("id") ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "tech_insights" ADD CONSTRAINT "tech_insights_category_id_fkey" FOREIGN KEY ("category_id") REFERENCES "tech_categories"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "bookmarks" ADD CONSTRAINT "bookmarks_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "bookmarks" ADD CONSTRAINT "bookmarks_insight_id_fkey" FOREIGN KEY ("insight_id") REFERENCES "tech_insights"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "quiz_questions" ADD CONSTRAINT "quiz_questions_insight_id_fkey" FOREIGN KEY ("insight_id") REFERENCES "tech_insights"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "quiz_options" ADD CONSTRAINT "quiz_options_question_id_fkey" FOREIGN KEY ("question_id") REFERENCES "quiz_questions"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "quiz_attempts" ADD CONSTRAINT "quiz_attempts_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "quiz_attempts" ADD CONSTRAINT "quiz_attempts_insight_id_fkey" FOREIGN KEY ("insight_id") REFERENCES "tech_insights"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "quiz_responses" ADD CONSTRAINT "quiz_responses_quiz_attempt_id_fkey" FOREIGN KEY ("quiz_attempt_id") REFERENCES "quiz_attempts"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "quiz_responses" ADD CONSTRAINT "quiz_responses_question_id_fkey" FOREIGN KEY ("question_id") REFERENCES "quiz_questions"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "quiz_responses" ADD CONSTRAINT "quiz_responses_selected_option_id_fkey" FOREIGN KEY ("selected_option_id") REFERENCES "quiz_options"("id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "daily_activities" ADD CONSTRAINT "daily_activities_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE;
