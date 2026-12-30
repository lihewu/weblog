export const themes = { spring: '春暖', autumn: '秋实', night: '深夜' }
export const wallpapers = {
  spring: ['sea', 'autumn'],
  autumn: ['autumn', 'sea'],
  night: ['moon', 'stars'],
} as const
export const accents = { auto: '跟随主题', jade: '薄荷青', gold: '琥珀', blue: '海蓝', rose: '莓果' }

export type Theme = keyof typeof themes
export type Wallpaper = typeof wallpapers[Theme][number]
export type Accent = keyof typeof accents

export interface Preferences {
  theme: Theme
  lastLight: Exclude<Theme, 'night'>
  wallpaper: Record<Theme, Wallpaper>
  accent: Accent
  transparency: number
  blur: number
  reading: 'blur' | 'plain'
  randomize: boolean
}

function bounded(value: unknown, max: number, fallback: number) {
  return typeof value === 'number' && Number.isFinite(value)
    ? Math.min(max, Math.max(0, Math.round(value)))
    : fallback
}

export function preferences(input?: unknown): Preferences {
  const raw = (typeof input === 'object' && input ? input : {}) as Partial<Preferences>
  const theme = raw.theme === 'autumn' || raw.theme === 'night' ? raw.theme : 'spring'
  const pick = (key: Theme) => {
    const [first, second] = wallpapers[key]
    return raw.wallpaper?.[key] === second ? second : first
  }
  return {
    theme,
    lastLight: theme === 'night' ? (raw.lastLight === 'autumn' ? 'autumn' : 'spring') : theme,
    wallpaper: { spring: pick('spring'), autumn: pick('autumn'), night: pick('night') },
    accent: typeof raw.accent === 'string' && Object.hasOwn(accents, raw.accent) ? raw.accent : 'auto',
    transparency: bounded(raw.transparency, 40, 10),
    blur: bounded(raw.blur, 24, 0),
    reading: raw.reading === 'plain' ? 'plain' : 'blur',
    randomize: raw.randomize === true,
  }
}

export function selectTheme(settings: Preferences, theme: Theme) {
  if (theme !== 'night') settings.lastLight = theme
  settings.theme = theme
}

export function shuffleWallpaper(settings: Preferences, avoidRepeat: boolean) {
  const { theme, wallpaper } = settings
  const pool = wallpapers[theme].filter(value => !avoidRepeat || value !== wallpaper[theme])
  wallpaper[theme] = pool[Math.floor(Math.random() * pool.length)] ?? wallpapers[theme][0]
}
