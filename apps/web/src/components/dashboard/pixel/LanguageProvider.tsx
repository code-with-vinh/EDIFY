"use client";

import { ConfigProvider } from "antd";
import enUS from "antd/locale/en_US";
import viVN from "antd/locale/vi_VN";
import {
  createContext,
  useCallback,
  useContext,
  useMemo,
  useSyncExternalStore,
  type ReactNode,
} from "react";

import { getStoredLocale, storeLocale, type Locale } from "./i18n-storage";
import { t as translate } from "./i18n";

/**
 * Internationalization layer for the pixel dashboard (Requirements 12.4, 12.8).
 *
 * `LanguageProvider` owns the active `Locale`, persists changes through to
 * `localStorage`, and feeds Ant Design's `ConfigProvider` so built-in
 * component text matches the selected language (Req 12.8). `useI18n` exposes
 * the active locale, a setter that re-renders all dashboard text synchronously
 * (Req 12.4), and a `t` accessor bound to the current locale.
 */

/** Value exposed by the language context. */
export type LanguageContextValue = {
  /** The active interface language. */
  locale: Locale;
  /** Switch the active language and persist the choice. */
  setLocale: (next: Locale) => void;
  /** Resolve a dictionary key for the active locale. */
  t: (key: string) => string;
};

const LanguageContext = createContext<LanguageContextValue | null>(null);

const antdLocaleByLocale = { vi: viVN, en: enUS } as const;

/** Storage key for the persisted locale (mirrors `i18n-storage`). */
const LANG_KEY = "edify.lang";

/**
 * External-store plumbing for the persisted locale.
 *
 * The locale lives in `localStorage` (an external system), so the dashboard
 * subscribes to it via `useSyncExternalStore` rather than mirroring it into an
 * effect. This both avoids synchronizing state inside an effect body and lets
 * React render the server snapshot during hydration, then reconcile to the
 * client value without a hydration mismatch.
 */
const localeListeners = new Set<() => void>();

function notifyLocaleListeners(): void {
  for (const listener of localeListeners) {
    listener();
  }
}

function subscribeLocale(onStoreChange: () => void): () => void {
  localeListeners.add(onStoreChange);

  // Reflect locale changes made in other tabs/windows.
  const handleStorage = (event: StorageEvent) => {
    if (event.key === null || event.key === LANG_KEY) {
      onStoreChange();
    }
  };
  if (typeof window !== "undefined") {
    window.addEventListener("storage", handleStorage);
  }

  return () => {
    localeListeners.delete(onStoreChange);
    if (typeof window !== "undefined") {
      window.removeEventListener("storage", handleStorage);
    }
  };
}

/**
 * Server (and initial hydration) snapshot: always the default locale so the
 * server-rendered markup matches the client's first paint, avoiding a
 * hydration mismatch. The persisted choice is read on the client immediately
 * after hydration via `getStoredLocale`.
 */
function getServerLocaleSnapshot(): Locale {
  return "vi";
}

type LanguageProviderProps = {
  children: ReactNode;
};

/**
 * React context provider that exposes `{ locale, setLocale }`, sourcing the
 * active locale from persisted storage and wrapping its subtree in Ant
 * Design's `ConfigProvider`.
 *
 * SSR/hydration: `useSyncExternalStore` renders the default locale (`"vi"`) on
 * the server and during hydration, then reconciles to the persisted value on
 * the client. This keeps the first server/client paint identical while still
 * honoring the stored choice, without synchronizing state inside an effect.
 */
export function LanguageProvider({ children }: LanguageProviderProps) {
  const locale = useSyncExternalStore(
    subscribeLocale,
    getStoredLocale,
    getServerLocaleSnapshot,
  );

  const setLocale = useCallback((next: Locale) => {
    storeLocale(next);
    notifyLocaleListeners();
  }, []);

  const value = useMemo<LanguageContextValue>(
    () => ({
      locale,
      setLocale,
      t: (key: string) => translate(locale, key),
    }),
    [locale, setLocale],
  );

  return (
    <LanguageContext.Provider value={value}>
      <ConfigProvider locale={antdLocaleByLocale[locale]}>{children}</ConfigProvider>
    </LanguageContext.Provider>
  );
}

/**
 * Access the active locale, the locale setter, and a locale-bound `t`.
 *
 * @throws If called outside a `LanguageProvider`.
 */
export function useI18n(): LanguageContextValue {
  const context = useContext(LanguageContext);
  if (context === null) {
    throw new Error("useI18n must be used within a LanguageProvider");
  }

  return context;
}
