export function socialLink(value: string | null | undefined, domain: string): string | null {
  if (!value) return null;
  try {
    const url = new URL(value);
    return url.protocol === 'https:' && [domain, `www.${domain}`].includes(url.hostname)
      ? url.href
      : null;
  } catch {
    return null;
  }
}
