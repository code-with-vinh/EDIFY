import fc from "fast-check";
import { afterEach, describe, expect, it } from "vitest";

import { getStoredLocale, storeLocale, type Locale } from "./i18n-storage";

const LANG_KEY = "edify.lang";
const locale = fc.constantFrom<Locale>("vi", "en");

afterEach(() => {
  window.localStorage.clear();
});

describe("Property 11: Locale persistence and default", () => {
  // Validates: Requirements 12.3, 12.6
  it("returns 'vi' when storage is empty", () => {
    window.localStorage.clear();
    expect(getStoredLocale()).toBe("vi");
  });

  // Validates: Requirements 12.3
  it("returns 'vi' for any invalid (non-locale) stored value", () => {
    fc.assert(
      fc.property(
        fc.string().filter((s) => s !== "vi" && s !== "en"),
        (invalid) => {
          window.localStorage.clear();
          window.localStorage.setItem(LANG_KEY, invalid);
          return getStoredLocale() === "vi";
        },
      ),
    );
  });

  // Validates: Requirements 12.6
  it("returns the exact previously stored locale for any valid locale", () => {
    fc.assert(
      fc.property(locale, (value) => {
        window.localStorage.clear();
        window.localStorage.setItem(LANG_KEY, value);
        return getStoredLocale() === value;
      }),
    );
  });

  // Validates: Requirements 12.6
  it("round-trips: storeLocale(x) then getStoredLocale() yields x", () => {
    fc.assert(
      fc.property(locale, (value) => {
        window.localStorage.clear();
        storeLocale(value);
        return getStoredLocale() === value;
      }),
    );
  });

  // Validates: Requirements 12.6
  it("persists the latest stored locale across repeated writes (simulated reloads)", () => {
    fc.assert(
      fc.property(fc.array(locale, { minLength: 1, maxLength: 10 }), (writes) => {
        window.localStorage.clear();
        for (const value of writes) {
          storeLocale(value);
        }
        // A subsequent load reads back the last persisted choice.
        return getStoredLocale() === writes[writes.length - 1];
      }),
    );
  });
});
