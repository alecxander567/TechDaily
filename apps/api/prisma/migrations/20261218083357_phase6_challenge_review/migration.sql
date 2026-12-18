-- AlterTable
ALTER TABLE `user_challenge_attempts` ADD COLUMN `review_feedback` TEXT NULL,
    ADD COLUMN `reviewed_at` DATETIME(3) NULL,
    ADD COLUMN `verdict` ENUM('CORRECT', 'INCORRECT') NULL;
