-- CreateTable
CREATE TABLE `tech_news_items` (
    `id` VARCHAR(191) NOT NULL,
    `content_date` DATE NOT NULL,
    `hn_id` INTEGER NOT NULL,
    `rank` INTEGER NOT NULL,
    `title` VARCHAR(191) NOT NULL,
    `url` TEXT NULL,
    `author` VARCHAR(191) NOT NULL,
    `score` INTEGER NOT NULL,
    `comments_count` INTEGER NOT NULL,
    `story_time` DATETIME(3) NOT NULL,
    `fetched_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    INDEX `tech_news_items_content_date_rank_idx`(`content_date`, `rank`),
    UNIQUE INDEX `tech_news_items_content_date_hn_id_key`(`content_date`, `hn_id`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
