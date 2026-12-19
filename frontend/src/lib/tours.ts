/** Guided tours by route: each entry is a key under `tour.<key>` in the locale files with `steps` items. */
export const TOURS: Record<string, { key: string; steps: number }> = {
  '/': { key: 'inbox', steps: 3 },
  '/summary': { key: 'summary', steps: 3 },
  '/entities': { key: 'entities', steps: 2 },
  '/models': { key: 'models', steps: 3 },
  '/users': { key: 'users', steps: 3 },
}
