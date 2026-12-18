-- CreateTable
CREATE TABLE `content_generation_runs` (
    `id` VARCHAR(191) NOT NULL,
    `content_date` DATE NULL,
    `content_type` ENUM('CHALLENGE', 'INSIGHT', 'QUIZ') NOT NULL,
    `reference_id` VARCHAR(191) NULL,
    `provider` VARCHAR(191) NOT NULL,
    `prompt_version` INTEGER NOT NULL,
    `status` ENUM('STARTED', 'SUCCEEDED', 'FAILED') NOT NULL DEFAULT 'STARTED',
    `error_message` TEXT NULL,
    `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `completed_at` DATETIME(3) NULL,

    INDEX `content_generation_runs_content_type_status_idx`(`content_type`, `status`),
    INDEX `content_generation_runs_content_date_idx`(`content_date`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
