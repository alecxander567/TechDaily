-- AlterTable
ALTER TABLE `users` ADD COLUMN `preferred_language_id` VARCHAR(191) NULL;

-- AddForeignKey
ALTER TABLE `users` ADD CONSTRAINT `users_preferred_language_id_fkey` FOREIGN KEY (`preferred_language_id`) REFERENCES `programming_languages`(`id`) ON DELETE SET NULL ON UPDATE CASCADE;
