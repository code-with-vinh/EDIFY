import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";

import { LanguageProvider } from "./LanguageProvider";
import { SkillCityPanel, SKILL_BUILDINGS, getSkillBuildingImageSrc } from "./SkillCityPanel";

/** Render the panel inside the language provider the component requires. */
function renderSkillCity(ui: React.ReactElement) {
  return render(<LanguageProvider>{ui}</LanguageProvider>);
}

/**
 * The six skill buildings in fixed left-to-right order with their Vietnamese
 * display labels and mapped learning routes (Req 6.2, 6.4, Property 4). Default
 * locale is Vietnamese, so these are the labels rendered without switching.
 */
const EXPECTED_BUILDINGS = [
  { skill: "NGHE", label: "NGHE", href: "/listening" },
  { skill: "NOI", label: "NÓI", href: undefined },
  { skill: "DOC", label: "ĐỌC", href: "/reading" },
  { skill: "VIET", label: "VIẾT", href: undefined },
  { skill: "VOCAB", label: "VOCAB", href: "/vocabulary" },
  { skill: "GRAMMAR", label: "GRAMMAR", href: "/grammar" },
] as const;

describe("SkillCityPanel", () => {
  it("renders exactly six skill buildings (Req 6.2)", () => {
    const { container } = renderSkillCity(<SkillCityPanel />);

    const buildings = container.querySelectorAll("[data-skill]");
    expect(buildings).toHaveLength(6);
  });

  it("renders the six buildings in fixed left-to-right order (Req 6.2)", () => {
    const { container } = renderSkillCity(<SkillCityPanel />);

    const renderedOrder = Array.from(
      container.querySelectorAll("[data-skill]"),
    ).map((node) => node.getAttribute("data-skill"));

    expect(renderedOrder).toEqual(
      EXPECTED_BUILDINGS.map((building) => building.skill),
    );
  });

  it("renders each building with its correct Vietnamese label (Req 6.2)", () => {
    const { container } = renderSkillCity(<SkillCityPanel />);

    for (const { skill, label } of EXPECTED_BUILDINGS) {
      const building = container.querySelector(`[data-skill="${skill}"]`);
      expect(building, `building ${skill} should be rendered`).not.toBeNull();
      // The label is exposed both as the accessible name and as visible text.
      expect(building).toHaveAccessibleName(label);
      expect(within(building as HTMLElement).getByText(label)).toBeInTheDocument();
    }
  });

  it("renders all expected Vietnamese labels in document order (Req 6.2)", () => {
    const { container } = renderSkillCity(<SkillCityPanel />);

    const renderedLabels = Array.from(
      container.querySelectorAll(".pixel-building__label"),
    ).map((node) => node.textContent);

    expect(renderedLabels).toEqual(
      EXPECTED_BUILDINGS.map((building) => building.label),
    );
  });

  it("renders a skill icon inside every building (Req 6.4, 11.4)", () => {
    const { container } = renderSkillCity(<SkillCityPanel />);

    for (const { skill } of EXPECTED_BUILDINGS) {
      const building = container.querySelector(`[data-skill="${skill}"]`);
      const icon = building?.querySelector(".pixel-building__icon svg");
      expect(icon, `building ${skill} should render an icon`).not.toBeNull();
    }
  });

  it("routes completed skills and renders coming-soon skills as buttons", () => {
    const { container } = renderSkillCity(<SkillCityPanel />);

    for (const { skill, href } of EXPECTED_BUILDINGS) {
      const building = container.querySelector(`[data-skill="${skill}"]`);
      if (href) {
        expect(building?.tagName.toLowerCase()).toBe("a");
        expect(building).toHaveAttribute("href", href);
      } else {
        expect(building?.tagName.toLowerCase()).toBe("button");
        expect(building).not.toHaveAttribute("href");
      }
    }
  });

  it("shows a development notice for speaking and writing", async () => {
    const user = userEvent.setup();
    renderSkillCity(<SkillCityPanel />);

    await user.click(screen.getByRole("button", { name: "NÓI" }));
    expect(await screen.findByText("Tính năng đang phát triển.")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "VIẾT" }));
    expect(await screen.findAllByText("Tính năng đang phát triển.")).not.toHaveLength(0);
  });

  it("keeps the SKILL_BUILDINGS source table in sync with the rendered hrefs (Req 6.5)", () => {
    // Guards the single source-of-truth route table against drift.
    expect(
      SKILL_BUILDINGS.map((building) => ({
        skill: building.skill,
        href: building.href,
      })),
    ).toEqual(
      EXPECTED_BUILDINGS.map(({ skill, href }) => ({ skill, href })),
    );
  });

  it("renders the panel title and description (Req 6.1)", () => {
    renderSkillCity(<SkillCityPanel />);

    expect(screen.getByText("PHỐ KỸ NĂNG TIẾNG ANH")).toBeInTheDocument();
    expect(
      screen.getByText(
        "Khám phá các tòa nhà kỹ năng và nâng cấp mỗi ngày!",
      ),
    ).toBeInTheDocument();
  });

  it("maps placement levels onto the corresponding skill buildings", () => {
    const { container } = renderSkillCity(
      <SkillCityPanel skillLevels={{ NGHE: "A2", DOC: "B1", VOCAB: "B2", GRAMMAR: "C1" }} />,
    );

    expect(within(container.querySelector('[data-skill="NGHE"]') as HTMLElement).getByText("A2")).toBeInTheDocument();
    expect(within(container.querySelector('[data-skill="DOC"]') as HTMLElement).getByText("B1")).toBeInTheDocument();
    expect(within(container.querySelector('[data-skill="NOI"]') as HTMLElement).getByText("Coming soon")).toBeInTheDocument();
  });

  it("maps every skill and CEFR level to the uploaded pixel-city building assets", () => {
    const levels = ["A1", "A2", "B1", "B2", "C1", "C2"] as const;

    expect(
      levels.flatMap((level) =>
        SKILL_BUILDINGS.map((building) => getSkillBuildingImageSrc(building.skill, level)),
      ),
    ).toEqual([
      "/pixel-city/A1_Lis.png",
      "/pixel-city/A1_Spe.png",
      "/pixel-city/A1_Read.png",
      "/pixel-city/A1_Wri.png",
      "/pixel-city/A1_Vocab.png",
      "/pixel-city/A1_Gram.png",
      "/pixel-city/A2_Lis.png",
      "/pixel-city/A2_Spe.png",
      "/pixel-city/A2_Read.png",
      "/pixel-city/A2_Wri.png",
      "/pixel-city/A2_Vocab.png",
      "/pixel-city/A2_Gram.png",
      "/pixel-city/B1_Lis.png",
      "/pixel-city/B1_Spe.png",
      "/pixel-city/B1_Read.png",
      "/pixel-city/B1_Wri.png",
      "/pixel-city/B1_Vocab.png",
      "/pixel-city/B1_Gram.png",
      "/pixel-city/B2_Lis.png",
      "/pixel-city/B2_Spe.png",
      "/pixel-city/B2_Read.png",
      "/pixel-city/B2_Wri.png",
      "/pixel-city/B2_Vocab.png",
      "/pixel-city/B2_Gram.png",
      "/pixel-city/C1_Lis.png",
      "/pixel-city/C1_Spe.png",
      "/pixel-city/C1_Read.png",
      "/pixel-city/C1_Wri.png",
      "/pixel-city/C1_Vocab.png",
      "/pixel-city/C1_Gram.png",
      "/pixel-city/C2_Lis.png",
      "/pixel-city/C2_Spe.png",
      "/pixel-city/C2_Read.png",
      "/pixel-city/C2_Wri.png",
      "/pixel-city/C2_Vocab.png",
      "/pixel-city/C2_Gram.png",
    ]);
  });

  it("renders building images using each skill's current level and defaults unmeasured skills to A1", () => {
    const { container } = renderSkillCity(
      <SkillCityPanel skillLevels={{ NGHE: "A2", DOC: "B1", VOCAB: "B2", GRAMMAR: "C1" }} />,
    );

    expect(
      container.querySelector('[data-skill="NGHE"] img')?.getAttribute("src"),
    ).toContain("/pixel-city/A2_Lis.png");
    expect(
      container.querySelector('[data-skill="DOC"] img')?.getAttribute("src"),
    ).toContain("/pixel-city/B1_Read.png");
    expect(
      container.querySelector('[data-skill="NOI"] img')?.getAttribute("src"),
    ).toContain("/pixel-city/A1_Spe.png");
    expect(
      container.querySelector('[data-skill="VIET"] img')?.getAttribute("src"),
    ).toContain("/pixel-city/A1_Wri.png");
    expect(
      container.querySelector('[data-skill="VOCAB"] img')?.getAttribute("src"),
    ).toContain("/pixel-city/B2_Vocab.png");
    expect(
      container.querySelector('[data-skill="GRAMMAR"] img')?.getAttribute("src"),
    ).toContain("/pixel-city/C1_Gram.png");
  });
});
