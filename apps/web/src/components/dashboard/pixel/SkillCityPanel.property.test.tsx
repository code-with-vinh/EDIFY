import { cleanup, render } from "@testing-library/react";
import fc from "fast-check";
import { afterEach, describe, expect, it } from "vitest";

import type { Locale } from "./i18n-storage";
import { messages } from "./i18n";
import { LanguageProvider } from "./LanguageProvider";
import { SkillCityPanel, SKILL_BUILDINGS } from "./SkillCityPanel";
import type { SkillKey } from "./types";

/**
 * Property 4: Skill building set invariant.
 *
 * `SkillCityPanel` always renders exactly six buildings in a fixed
 * left-to-right order of stable skill keys [NGHE, NOI, DOC, VIET, VOCAB,
 * GRAMMAR], each with a defined navigation target (non-empty href) and a
 * non-empty accessible name. The displayed labels match the active language:
 * vi ["NGHE","NÓI","ĐỌC","VIẾT","VOCAB","GRAMMAR"] and en
 * ["LISTENING","SPEAKING","READING","WRITING","VOCABULARY","GRAMMAR"]. The
 * key, order, and route never change with language.
 *
 * **Validates: Requirements 6.2, 6.3, 6.4**
 */

/** The fixed, language-independent left-to-right order of skill keys. */
const EXPECTED_SKILL_ORDER: readonly SkillKey[] = [
  "NGHE",
  "NOI",
  "DOC",
  "VIET",
  "VOCAB",
  "GRAMMAR",
] as const;

const LANG_KEY = "edify.lang";

/**
 * Render the panel for a given locale. The locale is driven through
 * `LanguageProvider`, which reads the persisted choice from `localStorage`
 * after mount — so we seed storage before rendering. Testing Library flushes
 * effects within `act`, so the provider settles on the requested locale before
 * assertions run.
 */
function renderForLocale(locale: Locale) {
  window.localStorage.setItem(LANG_KEY, locale);
  return render(
    <LanguageProvider>
      <SkillCityPanel />
    </LanguageProvider>,
  );
}

/** Read the six rendered buildings in DOM order. */
function renderedBuildings(container: HTMLElement): HTMLElement[] {
  return Array.from(container.querySelectorAll<HTMLElement>("[data-skill]"));
}

afterEach(() => {
  cleanup();
  window.localStorage.clear();
});

describe("Property 4: skill building set invariant", () => {
  it("exports exactly six buildings in fixed order with either a route or coming-soon action", () => {
    // Structural invariants of the source-of-truth table itself. These hold
    // independent of language: exactly six entries, the fixed left-to-right
    // order, unique skill keys, and a defined (non-empty) navigation target.
    expect(SKILL_BUILDINGS).toHaveLength(EXPECTED_SKILL_ORDER.length);

    const keys = SKILL_BUILDINGS.map((b) => b.skill);
    expect(keys).toEqual([...EXPECTED_SKILL_ORDER]);
    expect(new Set(keys).size).toBe(SKILL_BUILDINGS.length);

    for (const building of SKILL_BUILDINGS) {
      if (building.comingSoon) {
        expect(building.href).toBeUndefined();
      } else {
        expect(typeof building.href).toBe("string");
        expect(building.href?.trim().length).toBeGreaterThan(0);
      }
      expect(building.accentColor.trim().length).toBeGreaterThan(0);
    }
  });

  it("renders six buildings in fixed order with locale-correct labels and non-empty accessible names", () => {
    fc.assert(
      fc.property(fc.constantFrom<Locale>("vi", "en"), (locale) => {
        const { container } = renderForLocale(locale);

        try {
          const buildings = renderedBuildings(container);

          // Exactly six buildings render.
          expect(buildings).toHaveLength(EXPECTED_SKILL_ORDER.length);

          buildings.forEach((building, index) => {
            const expectedKey = EXPECTED_SKILL_ORDER[index];

            // Stable key and DOM order are language-independent (Req 6.2/6.3).
            expect(building.getAttribute("data-skill")).toBe(expectedKey);

            // Implemented skills navigate; planned skills expose a button.
            const href = building.getAttribute("href");
            if (SKILL_BUILDINGS[index].comingSoon) {
              expect(building.tagName.toLowerCase()).toBe("button");
              expect(href).toBeNull();
            } else {
              expect(building.tagName.toLowerCase()).toBe("a");
              expect((href ?? "").trim().length).toBeGreaterThan(0);
            }

            // Non-empty accessible name (Req 6.4).
            const accessibleName = building.getAttribute("aria-label");
            expect(accessibleName).not.toBeNull();
            expect((accessibleName ?? "").trim().length).toBeGreaterThan(0);

            // Displayed label matches the active language dictionary.
            const expectedLabel = messages[locale][`skill.${expectedKey}`];
            expect(accessibleName).toBe(expectedLabel);
            expect(building.textContent).toContain(expectedLabel);
          });
        } finally {
          cleanup();
          window.localStorage.clear();
        }
      }),
      { numRuns: 20 },
    );
  });

  it("matches the exact published label sets per language", () => {
    // Pin the concrete label sets the acceptance criteria name explicitly so a
    // dictionary regression is caught even if the generated runs miss a locale.
    const viLabels = EXPECTED_SKILL_ORDER.map((k) => messages.vi[`skill.${k}`]);
    const enLabels = EXPECTED_SKILL_ORDER.map((k) => messages.en[`skill.${k}`]);

    expect(viLabels).toEqual(["NGHE", "NÓI", "ĐỌC", "VIẾT", "VOCAB", "GRAMMAR"]);
    expect(enLabels).toEqual([
      "LISTENING",
      "SPEAKING",
      "READING",
      "WRITING",
      "VOCABULARY",
      "GRAMMAR",
    ]);
  });

  it("keeps key, order, and route identical across languages", () => {
    // Render both locales and assert the structural attributes (key, order,
    // href) are identical — only the displayed label may differ.
    const vi = renderForLocale("vi");
    const viShape = renderedBuildings(vi.container).map((b) => ({
      skill: b.getAttribute("data-skill"),
      href: b.getAttribute("href"),
    }));
    cleanup();
    window.localStorage.clear();

    const en = renderForLocale("en");
    const enShape = renderedBuildings(en.container).map((b) => ({
      skill: b.getAttribute("data-skill"),
      href: b.getAttribute("href"),
    }));

    expect(enShape).toEqual(viShape);
  });
});
