import { LandingTheme } from './models';

export const defaultHeroImages = [
  'brand/vida-fitness-training.jpg | Dos personas entrenan con mancuernas',
  'brand/vida-fitness-strength.jpg | Una atleta entrena fuerza con una mancuerna',
  'brand/vida-fitness-conditioning.jpg | Una persona corre en una caminadora',
].join('\n');

export const defaultLandingTheme = {
  accent: '#00e676',
  dark: '#1e1e1e',
  light: '#ffffff',
} satisfies LandingTheme;

type LandingThemeValues = Partial<{ [Key in keyof LandingTheme]: string | null }>;

function supportsVidaPalette(theme: LandingTheme): boolean {
  const channels = (color: string) =>
    [1, 3, 5].map((offset) => parseInt(color.slice(offset, offset + 2), 16));
  const luminance = (rgb: number[]) => {
    const [red, green, blue] = rgb.map((value) => {
      const normalized = value / 255;
      return normalized <= 0.04045 ? normalized / 12.92 : ((normalized + 0.055) / 1.055) ** 2.4;
    });
    return 0.2126 * red + 0.7152 * green + 0.0722 * blue;
  };
  const neutral = (rgb: number[]) => Math.max(...rgb) - Math.min(...rgb) <= 24;
  const [red, green, blue] = channels(theme.accent);
  const dark = channels(theme.dark);
  const light = channels(theme.light);
  const contrast = (rgb: number[]) => (luminance(rgb) + 0.05) / (luminance(dark) + 0.05);

  return (
    green > Math.max(red, blue) &&
    neutral(dark) &&
    neutral(light) &&
    contrast([red, green, blue]) >= 4.5 &&
    contrast(light) >= 4.5
  );
}

export function landingTheme(values?: LandingThemeValues | null): LandingTheme {
  const color = (value: string | null | undefined, fallback: string) =>
    value && /^#[\da-f]{6}$/i.test(value) ? value.toLowerCase() : fallback;

  const theme = {
    accent: color(values?.accent, defaultLandingTheme.accent),
    dark: color(values?.dark, defaultLandingTheme.dark),
    light: color(values?.light, defaultLandingTheme.light),
  };
  return supportsVidaPalette(theme) ? theme : defaultLandingTheme;
}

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
