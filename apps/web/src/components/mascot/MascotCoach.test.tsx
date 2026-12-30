import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { MascotCoach } from "./MascotCoach";

describe("MascotCoach", () => {
  it.each([
    ["coach", "talk"],
    ["success", "clap"],
    ["review", "sad"],
    ["celebration", "clap"],
    ["empty", "point"],
  ] as const)("uses the %s tone action by default", (tone, action) => {
    render(<MascotCoach message="Keep going" tone={tone} />);

    expect(
      screen.getByRole("img", { name: `EDIFY dragon mascot ${action} action` }),
    ).toBeInTheDocument();
  });

  it("allows a screen to override the tone action", () => {
    render(<MascotCoach action="idle" message="Waiting" tone="success" />);

    expect(
      screen.getByRole("img", { name: "EDIFY dragon mascot idle action" }),
    ).toBeInTheDocument();
  });
});
