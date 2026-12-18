-- Retire insights produced by the former GitHub README pipeline.
-- They are archived rather than deleted so bookmarks and quiz history keep
-- their references, while users no longer see them in listings.
UPDATE `tech_insights`
SET `status` = 'ARCHIVED'
WHERE `source_key` LIKE 'github-daily:%';
