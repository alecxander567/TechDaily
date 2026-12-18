/** Normalizes a title for duplicate comparison. */
function normalizeTitle(title: string): string {
  return title
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, " ")
    .trim();
}

/**
 * True when a generated title matches an existing one after normalization,
 * so the same topic is not published twice under slightly different wording.
 */
export function isDuplicateTitle(candidate: string, existingTitles: string[]): boolean {
  const normalized = normalizeTitle(candidate);
  if (!normalized) {
    return false;
  }
  return existingTitles.some((title) => normalizeTitle(title) === normalized);
}
