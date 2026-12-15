-- AlterTable
ALTER TABLE `daily_contents` ADD COLUMN `insight_id` VARCHAR(191) NULL;

-- CreateTable
CREATE TABLE `tech_categories` (
    `id` VARCHAR(191) NOT NULL,
    `name` VARCHAR(191) NOT NULL,
    `slug` VARCHAR(191) NOT NULL,
    `description` TEXT NULL,
    `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    UNIQUE INDEX `tech_categories_slug_key`(`slug`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `tech_insights` (
    `id` VARCHAR(191) NOT NULL,
    `title` VARCHAR(191) NOT NULL,
    `category_id` VARCHAR(191) NOT NULL,
    `introduction` TEXT NOT NULL,
    `body` TEXT NOT NULL,
    `practical_example` TEXT NOT NULL,
    `real_world_application` TEXT NOT NULL,
    `key_takeaway` TEXT NOT NULL,
    `estimated_read_minutes` INTEGER NOT NULL,
    `status` ENUM('DRAFT', 'PUBLISHED', 'ARCHIVED') NOT NULL DEFAULT 'DRAFT',
    `published_at` DATETIME(3) NULL,
    `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` DATETIME(3) NOT NULL,

    INDEX `tech_insights_status_published_at_idx`(`status`, `published_at`),
    INDEX `tech_insights_category_id_idx`(`category_id`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `bookmarks` (
    `id` VARCHAR(191) NOT NULL,
    `user_id` VARCHAR(191) NOT NULL,
    `insight_id` VARCHAR(191) NOT NULL,
    `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    INDEX `bookmarks_user_id_created_at_idx`(`user_id`, `created_at`),
    UNIQUE INDEX `bookmarks_user_id_insight_id_key`(`user_id`, `insight_id`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- AddForeignKey
ALTER TABLE `daily_contents` ADD CONSTRAINT `daily_contents_insight_id_fkey` FOREIGN KEY (`insight_id`) REFERENCES `tech_insights`(`id`) ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `tech_insights` ADD CONSTRAINT `tech_insights_category_id_fkey` FOREIGN KEY (`category_id`) REFERENCES `tech_categories`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `bookmarks` ADD CONSTRAINT `bookmarks_user_id_fkey` FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `bookmarks` ADD CONSTRAINT `bookmarks_insight_id_fkey` FOREIGN KEY (`insight_id`) REFERENCES `tech_insights`(`id`) ON DELETE CASCADE ON UPDATE CASCADE;
