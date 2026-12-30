import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { HintBar } from "./HintBar";
import { LanguageProvider } from "./LanguageProvider";

/** Render the bar inside the language provider the component requires. */
function renderHintBar(ui: React.ReactElement) {
  return render(<LanguageProvider>{ui}</LanguageProvider>);
}

describe("HintBar", () => {
  it("renders the exact Vietnamese hint text (Req 7.1)", () => {
    renderHintBar(<HintBar />);

    expect(
      screen.getByText(
        "Click vào từng tòa nhà để học và nâng cấp kỹ năng tương ứng!",
      ),
    ).toBeInTheDocument();
  });

  it("renders the hint inside a note region (Req 7.1)", () => {
    renderHintBar(<HintBar />);

    const note = screen.getByRole("note");
    expect(note).toHaveClass("pixel-hint-bar");
    expect(note).toHaveTextContent(
      "Click vào từng tòa nhà để học và nâng cấp kỹ năng tương ứng!",
    );
  });
});
