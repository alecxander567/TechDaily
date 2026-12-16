-- AlterTable
ALTER TABLE `coding_challenges` ADD COLUMN `source_key` VARCHAR(191) NULL;

-- CreateIndex
CREATE UNIQUE INDEX `coding_challenges_source_key_key` ON `coding_challenges`(`source_key`);
