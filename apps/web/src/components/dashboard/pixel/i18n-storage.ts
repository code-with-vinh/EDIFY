export type Locale = "vi" | "en";

const LANG_KEY = "edify.lang";
const DEFAULT_LOCALE: Locale = "vi";

function isLocale(value: string | null): value is Locale {
  return value === "vi" || value === "en";
}

export function getStoredLocale(): Locale {
  if (typeof window === "undefined") {
    return DEFAULT_LOCALE;
  }

  const stored = window.localStorage.getItem(LANG_KEY);
  return isLocale(stored) ? stored : DEFAULT_LOCALE;
}

export function storeLocale(next: Locale): void {
  if (typeof window === "undefined") {
    return;
  }

  window.localStorage.setItem(LANG_KEY, next);
}
