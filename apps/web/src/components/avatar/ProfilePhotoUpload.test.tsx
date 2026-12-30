import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { ProfilePhotoUpload } from "./ProfilePhotoUpload";

describe("ProfilePhotoUpload", () => {
  beforeEach(() => {
    vi.stubGlobal("URL", {
      createObjectURL: vi.fn(() => "blob:profile-preview"),
      revokeObjectURL: vi.fn(),
    });
  });

  it("previews the selected file and uploads only after confirmation", async () => {
    const onConfirm = vi.fn().mockResolvedValue(undefined);
    const { container } = render(<ProfilePhotoUpload uploading={false} onConfirm={onConfirm} />);
    const input = container.querySelector('input[type="file"]');
    const file = new File(["avatar"], "my-avatar.png", { type: "image/png" });

    expect(input).not.toBeNull();
    fireEvent.change(input!, { target: { files: [file] } });

    expect(await screen.findByRole("img", { name: "Selected profile photo preview" })).toHaveAttribute(
      "src",
      "blob:profile-preview",
    );
    expect(screen.getByText("my-avatar.png")).toBeInTheDocument();
    expect(onConfirm).not.toHaveBeenCalled();

    fireEvent.click(screen.getByRole("button", { name: "Use this photo" }));

    await waitFor(() => expect(onConfirm).toHaveBeenCalledWith(file));
    await waitFor(() => expect(screen.getByRole("dialog", { hidden: true })).not.toBeVisible());
  });

  it("does not upload when the preview is cancelled", async () => {
    const onConfirm = vi.fn().mockResolvedValue(undefined);
    const { container } = render(<ProfilePhotoUpload uploading={false} onConfirm={onConfirm} />);
    const input = container.querySelector('input[type="file"]');
    const file = new File(["avatar"], "cancelled.webp", { type: "image/webp" });

    fireEvent.change(input!, { target: { files: [file] } });
    expect(await screen.findByText("cancelled.webp")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Cancel" }));

    await waitFor(() => expect(screen.getByRole("dialog", { hidden: true })).not.toBeVisible());
    expect(onConfirm).not.toHaveBeenCalled();
  });
});
