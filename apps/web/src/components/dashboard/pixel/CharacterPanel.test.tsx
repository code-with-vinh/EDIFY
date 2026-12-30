import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import type { AvatarEquipment } from "@/lib/avatar-api";

import { CharacterPanel } from "./CharacterPanel";
import { LanguageProvider } from "./LanguageProvider";

/** Render the panel inside the language provider the component requires. */
function renderCharacter(ui: React.ReactElement) {
  return render(<LanguageProvider>{ui}</LanguageProvider>);
}

const baseProps = {
  username: "linhpham",
  avatarEquipment: [] as AvatarEquipment[],
  level: 7,
  levelXp: 50,
  levelXpTarget: 100,
  resources: { star: 12, coin: 340 },
  status: "ready" as const,
};

describe("CharacterPanel", () => {
  it("renders the title 'NHÂN VẬT' (Req 5.1)", () => {
    renderCharacter(<CharacterPanel {...baseProps} />);
    expect(screen.getByText("NHÂN VẬT")).toBeInTheDocument();
  });

  it("renders the username (Req 5.2)", () => {
    renderCharacter(<CharacterPanel {...baseProps} />);
    expect(screen.getByText("linhpham")).toBeInTheDocument();
  });

  it("renders the level as 'Lv. {level}' (Req 5.2)", () => {
    renderCharacter(<CharacterPanel {...baseProps} />);
    expect(screen.getByText("Lv. 7")).toBeInTheDocument();
  });

  it("renders the XP text in '{levelXp}/{levelXpTarget}XP' format (Req 5.2)", () => {
    renderCharacter(<CharacterPanel {...baseProps} />);
    expect(screen.getByText("50/100XP")).toBeInTheDocument();
  });

  it("renders the XP bar filled proportionally to the XP ratio (Req 5.4)", () => {
    renderCharacter(<CharacterPanel {...baseProps} levelXp={50} levelXpTarget={100} />);

    // 50 / 100 => 50%.
    const bar = screen.getByRole("progressbar");
    expect(bar).toHaveAttribute("aria-valuenow", "50");
  });

  it("guards a non-positive XP target with a 0% bar (Req 5.4)", () => {
    renderCharacter(<CharacterPanel {...baseProps} levelXp={10} levelXpTarget={0} />);

    expect(screen.getByText("10/0XP")).toBeInTheDocument();
    const bar = screen.getByRole("progressbar");
    expect(bar).toHaveAttribute("aria-valuenow", "0");
  });

  it("renders the points and Non La resource values (Req 5.3)", () => {
    renderCharacter(<CharacterPanel {...baseProps} />);

    expect(screen.getByText("12")).toBeInTheDocument();
    expect(screen.getByText("340")).toBeInTheDocument();
    expect(screen.queryByText("3")).not.toBeInTheDocument();
  });

  it("falls back to the default avatar when no equipment is supplied (Req 5.5)", () => {
    const { container } = renderCharacter(<CharacterPanel {...baseProps} avatarEquipment={[]} />);

    expect(screen.getByLabelText("Default avatar appearance")).toBeInTheDocument();
    expect(container.querySelector(".edify-layered-avatar-base")).toHaveAttribute(
      "src",
      expect.stringContaining("body.png"),
    );
  });

  it("shows the character avatar instead of the uploaded profile photo", () => {
    const { container } = renderCharacter(
      <CharacterPanel {...baseProps} avatarUrl="https://res.cloudinary.com/demo/avatar.png" />,
    );

    expect(screen.getByLabelText("Default avatar appearance")).toBeInTheDocument();
    expect(container.querySelector(".edify-layered-avatar-base")).toHaveAttribute(
      "src",
      expect.stringContaining("body.png"),
    );
  });

  it("opens avatar customization from the character image", () => {
    renderCharacter(<CharacterPanel {...baseProps} />);

    expect(screen.getByRole("link", { name: "Edit avatar character" })).toHaveAttribute("href", "/avatar");
  });

  it("renders a skeleton on loading while preserving the panel frame (Req 10.2)", () => {
    renderCharacter(<CharacterPanel {...baseProps} status="loading" />);

    expect(screen.getByRole("region", { name: "NHÂN VẬT" })).toBeInTheDocument();
    // Data content is not rendered while loading.
    expect(screen.queryByText("50/100XP")).not.toBeInTheDocument();
  });

  it("renders an inline error while preserving the panel frame (Req 10.3)", () => {
    renderCharacter(<CharacterPanel {...baseProps} status="error" />);

    expect(screen.getByRole("region", { name: "NHÂN VẬT" })).toBeInTheDocument();
    expect(screen.getByRole("alert")).toBeInTheDocument();
    expect(screen.queryByText("50/100XP")).not.toBeInTheDocument();
  });
});
