const REQUEST_TIMEOUT_MS = 6_000;
const MAX_HTML_BYTES = 256 * 1024;
const IMAGE_EXTENSION = /\.(png|jpe?g|gif|webp|avif|svg)(\?.*)?$/i;

/** Blocks obvious internal targets; DNS rebinding is still out of scope. */
function isPrivateHost(hostname: string): boolean {
  const host = hostname.toLowerCase();
  if (host === "localhost" || host.endsWith(".local") || host === "::1") {
    return true;
  }
  const match = host.match(/^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$/);
  if (!match) {
    return false;
  }
  const first = Number(match[1]);
  const second = Number(match[2]);
  return (
    first === 10 ||
    first === 127 ||
    (first === 169 && second === 254) ||
    (first === 172 && second >= 16 && second <= 31) ||
    (first === 192 && second === 168)
  );
}

/** Reads at most MAX_HTML_BYTES so a huge article cannot exhaust memory. */
async function readLimitedText(response: Response): Promise<string> {
  if (!response.body) {
    return "";
  }
  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let received = 0;
  let text = "";
  try {
    while (received < MAX_HTML_BYTES) {
      const chunk = await reader.read();
      if (chunk.done) {
        break;
      }
      received += chunk.value.byteLength;
      text += decoder.decode(chunk.value, { stream: true });
    }
  } finally {
    await reader.cancel().catch(() => undefined);
  }
  return text + decoder.decode();
}

/** Decodes the handful of HTML entities that appear in meta tag values. */
function decodeHtmlEntities(value: string): string {
  return value
    .replace(/&amp;/g, "&")
    .replace(/&quot;/g, '"')
    .replace(/&#39;|&apos;/g, "'")
    .replace(/&lt;/g, "<")
    .replace(/&gt;/g, ">")
    .replace(/&#(x?)([0-9a-f]+);/gi, (_match, hex: string, code: string) =>
      String.fromCodePoint(Number.parseInt(code, hex ? 16 : 10)),
    );
}

/** Extracts an Open Graph or Twitter image from article HTML. */
export function extractImageUrl(html: string, articleUrl: string): string | null {
  const patterns = [
    /<meta[^>]+(?:property|name)=["']og:image["'][^>]+content=["']([^"']+)["']/i,
    /<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']og:image["']/i,
    /<meta[^>]+(?:property|name)=["']twitter:image["'][^>]+content=["']([^"']+)["']/i,
    /<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']twitter:image["']/i,
  ];

  for (const pattern of patterns) {
    const match = html.match(pattern);
    if (match?.[1]) {
      try {
        return new URL(decodeHtmlEntities(match[1].trim()), articleUrl).toString();
      } catch {
        return null;
      }
    }
  }
  return null;
}

/**
 * Best-effort thumbnail for a news story: a direct image link is returned as
 * is, otherwise the article's Open Graph image is read. Any failure yields null
 * so one uncooperative site never breaks the daily feed.
 */
export async function fetchArticleImage(articleUrl: string): Promise<string | null> {
  let parsed: URL;
  try {
    parsed = new URL(articleUrl);
  } catch {
    return null;
  }
  if (parsed.protocol !== "http:" && parsed.protocol !== "https:") {
    return null;
  }
  if (isPrivateHost(parsed.hostname)) {
    return null;
  }
  if (IMAGE_EXTENSION.test(parsed.pathname)) {
    return parsed.toString();
  }

  try {
    const response = await fetch(parsed, {
      signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS),
      redirect: "follow",
      headers: {
        Accept: "text/html,application/xhtml+xml",
        "User-Agent": "TechDaily/0.1 (daily tech news feed)",
      },
    });
    if (!response.ok || isPrivateHost(new URL(response.url).hostname)) {
      return null;
    }
    const contentType = response.headers.get("content-type") ?? "";
    if (!contentType.includes("text/html") && !contentType.includes("application/xhtml")) {
      return null;
    }
    return extractImageUrl(await readLimitedText(response), response.url);
  } catch {
    return null;
  }
}
