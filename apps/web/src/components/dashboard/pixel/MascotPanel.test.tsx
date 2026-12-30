import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { LanguageProvider } from "./LanguageProvider";
import { MascotPanel } from "./MascotPanel";

/** Render the panel inside the language provider the component requires. */
function renderMascot(ui: React.ReactElement) {
  return render(<LanguageProvider>{ui}</LanguageProvider>);
}

describe("MascotPanel", () => {
  it("renders the panel title 'PHI PHAI' (Req 3.1)", () => {
    renderMascot(<MascotPanel />);
    expect(screen.getByText("PHI PHAI")).toBeInTheDocument();
  });

  it("renders the encouraging speech text (Req 3.2)", () => {
    renderMascot(<MascotPanel />);
    expect(
      screen.getByText("Cùng mình xây phố tiếng Anh mỗi ngày nhé!"),
    ).toBeInTheDocument();
  });

  it("renders the speech bubble with a pointer toward the mascot (Req 3.3)", () => {
    const { container } = renderMascot(<MascotPanel />);

    // The bubble carries role="note" and the dedicated bubble class whose CSS
    // pointer is directed at the mascot rendered directly below it.
    const bubble = screen.getByRole("note");
    expect(bubble).toHaveClass("pixel-mascot-panel__bubble");
    expect(
      container.querySelector(".pixel-mascot-panel__mascot"),
    ).toBeInTheDocument();
  });

  it("renders the dragon mascot image", () => {
    renderMascot(<MascotPanel />);
    const image = screen.getByRole("img", { name: /dragon mascot/i });
    expect(image).toBeInTheDocument();
    expect(image).toHaveAttribute("src", expect.stringContaining("talk.png"));
    expect(image).toHaveStyle({ transform: "scaleX(-1)" });
  });
});
