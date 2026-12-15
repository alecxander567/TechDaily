-- AlterTable
ALTER TABLE `tech_insights` ADD COLUMN `source_key` VARCHAR(191) NULL;

-- CreateIndex
CREATE UNIQUE INDEX `tech_insights_source_key_key` ON `tech_insights`(`source_key`);

