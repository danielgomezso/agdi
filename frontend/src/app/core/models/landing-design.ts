export const defaultHeroImages = [
  'brand/vida-fitness-training.jpg | Dos personas entrenan con mancuernas',
  'brand/vida-fitness-strength.jpg | Una atleta entrena fuerza con una mancuerna',
  'brand/vida-fitness-conditioning.jpg | Una persona corre en una caminadora',
].join('\n');

export function heroImageSource(value: string): string | null {
  const source = value.trim();
  if (!source || /[|\r\n]/.test(source)) return null;
  if (/^(?:brand|assets)\/[\w./-]+$/i.test(source) && !source.includes('..')) return source;
  try {
    const url = new URL(source);
    return url.protocol === 'https:' && !url.username && !url.password ? url.href : null;
  } catch {
    return null;
  }
}

export function heroSlides(value: string) {
  return value.split(/\r?\n/).flatMap((line) => {
    const [path, ...description] = line.split('|');
    const source = heroImageSource(path);
    return source ? [{ source, description: description.join('|').trim() }] : [];
  });
}
