import fc from "fast-check";
import { describe, expect, it } from "vitest";

import { BRAND_TEXT, messages, t } from "./i18n";
import type { Locale } from "./i18n-storage";

/**
 * Property 10: Locale resolution and fallback.
 *
 * For any Locale in {vi, en} and any dictionary key, `t(locale, key)` returns a
 * non-empty string: the active-locale value when present, otherwise the
 * Vietnamese value, and never an empty string or the raw key (for keys that
 * exist). The brand string "EDIFY" is invariant under locale changes.
 *
 * **Validates: Requirements 12.7, 12.9**
 */

const LOCALES: Locale[] = ["vi", "en"];

// Every key that ships in the source-of-truth (Vietnamese) dictionary. These
// are the keys guaranteed to resolve to a non-empty value in any locale.
const KNOWN_KEYS = Object.keys(messages.vi);

const localeArb: fc.Arbitrary<Locale> = fc.constantFrom(...LOCALES);
const knownKeyArb: fc.Arbitrary<string> = fc.constantFrom(...KNOWN_KEYS);

describe("Property 10: locale resolution and fallback", () => {
  it("returns a non-empty string for any locale and any known key", () => {
    fc.assert(
      fc.property(localeArb, knownKeyArb, (locale, key) => {
        const value = t(locale, key);
        expect(typeof value).toBe("string");
        expect(value.length).toBeGreaterThan(0);
      }),
    );
  });

  it("never returns an empty string or the raw key for known keys", () => {
    fc.assert(
      fc.property(localeArb, knownKeyArb, (locale, key) => {
        const value = t(locale, key);
        expect(value).not.toBe("");
        expect(value).not.toBe(key);
      }),
    );
  });

  it("returns the active-locale value when present, else the Vietnamese fallback", () => {
    fc.assert(
      fc.property(localeArb, knownKeyArb, (locale, key) => {
        const value = t(locale, key);
        const active = messages[locale][key];
        const expected = active && active.length > 0 ? active : messages.vi[key];
        expect(value).toBe(expected);
      }),
    );
  });

  it("falls back to the Vietnamese value for keys missing in the English dictionary", () => {
    const viOnlyKeys = KNOWN_KEYS.filter((key) => !(key in messages.en));
    // Sanity: the fallback path is meaningful only if such keys can exist.
    // If English mirrors every key this list may be empty, which still holds.
    for (const key of viOnlyKeys) {
      expect(t("en", key)).toBe(messages.vi[key]);
    }
  });

  it('keeps the brand text "EDIFY" invariant under locale changes', () => {
    fc.assert(
      fc.property(localeArb, (locale) => {
        // BRAND_TEXT is a constant, not a dictionary key: it must not change
        // with the active locale.
        expect(BRAND_TEXT).toBe("EDIFY");
        // It is also never introduced as a translatable dictionary entry.
        expect(messages[locale]["brand"]).toBeUndefined();
      }),
    );
    expect(BRAND_TEXT).toBe("EDIFY");
  });
});
