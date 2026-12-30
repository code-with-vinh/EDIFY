"use client";

import { Segmented } from "antd";

import type { Locale } from "./i18n-storage";

type LanguageSwitcherProps = {
  /** The currently active interface language. */
  locale: Locale;
  /** Called with the newly selected language when the learner switches. */
  onChange: (next: Locale) => void;
};

/**
 * Standalone header control that switches the dashboard interface language
 * between Vietnamese and English (Requirements 12.1, 12.2).
 *
 * Rendered as an Ant Design `Segmented` with exactly two options labelled
 * "Tiếng Việt" (`vi`) and "English" (`en`). The option labels are the language
 * endonyms, so they stay identical regardless of the active locale. The active
 * option is visually indicated by `Segmented`'s selected state, and selecting
 * an option calls `onChange`; persistence is owned by `LanguageProvider`, so
 * this control writes no storage directly.
 *
 * It is a separate control from the three Action_Group controls so the action
 * group keeps exactly three controls (Req 12.2).
 */
export function LanguageSwitcher({ locale, onChange }: LanguageSwitcherProps) {
  return (
    <Segmented<Locale>
      className="pixel-language-switcher"
      aria-label="Language"
      value={locale}
      onChange={onChange}
      options={[
        { label: "Tiếng Việt", value: "vi" },
        { label: "English", value: "en" },
      ]}
    />
  );
}

export type { LanguageSwitcherProps };
