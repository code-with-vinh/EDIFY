import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { Headphones } from "lucide-react";
import { describe, expect, it, vi } from "vitest";

import { SkillBuilding } from "./SkillBuilding";

/**
 * `SkillBuilding` resolves its label from the parent (not the dictionary), so
 * it can be rendered in isolation without a `LanguageProvider`.
 */
function renderBuilding(props?: Partial<React.ComponentProps<typeof SkillBuilding>>) {
  return render(
    <SkillBuilding
      skill="NGHE"
      label="NGHE"
      icon={<Headphones aria-hidden="true" />}
      href="/listening"
      accentColor="#4a90d9"
      {...props}
    />,
  );
}

describe("SkillBuilding", () => {
  describe("unlocked", () => {
    it("renders as a navigable anchor with the mapped href (Req 6.5)", () => {
      const { container } = renderBuilding();

      const link = container.querySelector("[data-skill='NGHE']");
      expect(link?.tagName.toLowerCase()).toBe("a");
      expect(link).toHaveAttribute("href", "/listening");
      expect(link).toHaveAccessibleName("NGHE");
    });

    it("is focusable so it sits in the tab order (Req 6.6)", () => {
      const { container } = renderBuilding();

      const link = container.querySelector<HTMLElement>("[data-skill='NGHE']");
      expect(link).not.toBeNull();

      // The whole building is an interactive element that can receive focus;
      // the visible outline itself is a CSS concern (drawn outside the clip).
      link?.focus();
      expect(document.activeElement).toBe(link);
    });

    it("does not render a lock indicator (Req 6.7)", () => {
      const { container } = renderBuilding();

      expect(container.querySelector(".pixel-building__lock")).toBeNull();
      expect(container.querySelector(".pixel-building--locked")).toBeNull();
    });

    it("shows the measured CEFR level on the building sign", () => {
      renderBuilding({ level: "B1" });

      expect(screen.getByText("B1")).toHaveClass("is-measured");
    });

    it("renders a non-navigating button and runs its action when onClick is supplied", async () => {
      const user = userEvent.setup();
      const onClick = vi.fn();
      renderBuilding({ skill: "NOI", label: "NÓI", href: undefined, onClick });

      const button = screen.getByRole("button", { name: "NÓI" });
      expect(button).not.toHaveAttribute("href");
      await user.click(button);
      expect(onClick).toHaveBeenCalledOnce();
    });
  });

  describe("locked", () => {
    it("renders a non-navigable disabled button instead of a link (Req 6.7)", () => {
      const { container } = renderBuilding({ locked: true });

      const building = container.querySelector("[data-skill='NGHE']");
      expect(building?.tagName.toLowerCase()).toBe("button");

      // Non-navigable: no anchor / href is rendered.
      expect(container.querySelector("a")).toBeNull();
      expect(building).not.toHaveAttribute("href");
    });

    it("marks the locked building disabled and aria-disabled (Req 6.7)", () => {
      renderBuilding({ locked: true });

      const button = screen.getByRole("button", { name: /locked/i });
      expect(button).toBeDisabled();
      expect(button).toHaveAttribute("aria-disabled", "true");
    });

    it("renders the lock indicator and reduced-saturation locked styling (Req 6.7)", () => {
      const { container } = renderBuilding({ locked: true });

      expect(container.querySelector(".pixel-building__lock")).not.toBeNull();
      expect(
        container.querySelector(".pixel-building--locked"),
      ).not.toBeNull();
    });
  });
});
