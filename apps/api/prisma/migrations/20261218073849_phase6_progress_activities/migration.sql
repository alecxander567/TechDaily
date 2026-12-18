-- CreateTable
CREATE TABLE `daily_activities` (
    `id` VARCHAR(191) NOT NULL,
    `user_id` VARCHAR(191) NOT NULL,
    `activity_date` DATE NOT NULL,
    `activity_type` ENUM('CHALLENGE_COMPLETED', 'QUIZ_COMPLETED') NOT NULL,
    `reference_id` VARCHAR(191) NOT NULL,
    `completed_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    INDEX `daily_activities_user_id_activity_date_idx`(`user_id`, `activity_date`),
    UNIQUE INDEX `daily_activities_user_id_activity_type_reference_id_key`(`user_id`, `activity_type`, `reference_id`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- AddForeignKey
ALTER TABLE `daily_activities` ADD CONSTRAINT `daily_activities_user_id_fkey` FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE ON UPDATE CASCADE;
