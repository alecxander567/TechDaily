-- CreateTable
CREATE TABLE `coding_challenges` (
    `id` VARCHAR(191) NOT NULL,
    `title` VARCHAR(191) NOT NULL,
    `description` TEXT NOT NULL,
    `difficulty` ENUM('EASY', 'MEDIUM', 'HARD') NOT NULL,
    `category` VARCHAR(191) NOT NULL,
    `requirements` TEXT NOT NULL,
    `examples` TEXT NOT NULL,
    `reference_solution` TEXT NOT NULL,
    `status` ENUM('DRAFT', 'PUBLISHED', 'ARCHIVED') NOT NULL DEFAULT 'DRAFT',
    `published_at` DATETIME(3) NULL,
    `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` DATETIME(3) NOT NULL,

    INDEX `coding_challenges_status_published_at_idx`(`status`, `published_at`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `challenge_hints` (
    `id` VARCHAR(191) NOT NULL,
    `challenge_id` VARCHAR(191) NOT NULL,
    `content` TEXT NOT NULL,
    `sort_order` INTEGER NOT NULL,

    UNIQUE INDEX `challenge_hints_challenge_id_sort_order_key`(`challenge_id`, `sort_order`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `challenge_language_versions` (
    `id` VARCHAR(191) NOT NULL,
    `challenge_id` VARCHAR(191) NOT NULL,
    `language_id` VARCHAR(191) NOT NULL,
    `starter_code` TEXT NOT NULL,
    `reference_solution` TEXT NOT NULL,

    UNIQUE INDEX `challenge_language_versions_challenge_id_language_id_key`(`challenge_id`, `language_id`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `user_challenge_attempts` (
    `id` VARCHAR(191) NOT NULL,
    `user_id` VARCHAR(191) NOT NULL,
    `challenge_id` VARCHAR(191) NOT NULL,
    `language_id` VARCHAR(191) NOT NULL,
    `solution_text` TEXT NOT NULL,
    `status` ENUM('IN_PROGRESS', 'COMPLETED') NOT NULL DEFAULT 'IN_PROGRESS',
    `started_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `completed_at` DATETIME(3) NULL,
    `updated_at` DATETIME(3) NOT NULL,

    INDEX `user_challenge_attempts_user_id_status_idx`(`user_id`, `status`),
    UNIQUE INDEX `user_challenge_attempts_user_id_challenge_id_language_id_key`(`user_id`, `challenge_id`, `language_id`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `daily_contents` (
    `id` VARCHAR(191) NOT NULL,
    `content_date` DATE NOT NULL,
    `timezone_policy` VARCHAR(191) NOT NULL,
    `challenge_id` VARCHAR(191) NULL,
    `status` ENUM('DRAFT', 'NEEDS_REVIEW', 'APPROVED', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED', 'REJECTED', 'FAILED') NOT NULL DEFAULT 'DRAFT',
    `published_at` DATETIME(3) NULL,
    `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` DATETIME(3) NOT NULL,

    INDEX `daily_contents_status_content_date_idx`(`status`, `content_date`),
    UNIQUE INDEX `daily_contents_content_date_key`(`content_date`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- AddForeignKey
ALTER TABLE `challenge_hints` ADD CONSTRAINT `challenge_hints_challenge_id_fkey` FOREIGN KEY (`challenge_id`) REFERENCES `coding_challenges`(`id`) ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `challenge_language_versions` ADD CONSTRAINT `challenge_language_versions_challenge_id_fkey` FOREIGN KEY (`challenge_id`) REFERENCES `coding_challenges`(`id`) ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `challenge_language_versions` ADD CONSTRAINT `challenge_language_versions_language_id_fkey` FOREIGN KEY (`language_id`) REFERENCES `programming_languages`(`id`) ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `user_challenge_attempts` ADD CONSTRAINT `user_challenge_attempts_user_id_fkey` FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `user_challenge_attempts` ADD CONSTRAINT `user_challenge_attempts_challenge_id_fkey` FOREIGN KEY (`challenge_id`) REFERENCES `coding_challenges`(`id`) ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `user_challenge_attempts` ADD CONSTRAINT `user_challenge_attempts_language_id_fkey` FOREIGN KEY (`language_id`) REFERENCES `programming_languages`(`id`) ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `daily_contents` ADD CONSTRAINT `daily_contents_challenge_id_fkey` FOREIGN KEY (`challenge_id`) REFERENCES `coding_challenges`(`id`) ON DELETE SET NULL ON UPDATE CASCADE;
