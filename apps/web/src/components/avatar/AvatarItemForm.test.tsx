import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import { AvatarItemForm } from "./AvatarItemForm";

describe("AvatarItemForm", () => {
  it("uses file upload instead of asking staff for image URLs", () => {
    render(<AvatarItemForm submitting={false} onSubmit={vi.fn()} />);

    expect(screen.getByText("Select or drag a 800x800 PNG here")).toBeInTheDocument();
    expect(screen.queryByLabelText("Asset URL")).not.toBeInTheDocument();
    expect(screen.queryByLabelText("Preview URL")).not.toBeInTheDocument();
  });

  it("makes replacement optional when editing an existing item", () => {
    render(
      <AvatarItemForm
        submitting={false}
        onSubmit={vi.fn()}
        initial={{
          id: 1,
          name: "Green Shirt",
          category: "SHIRT",
          rarity: "COMMON",
          collection: null,
          price: 20,
          assetUrl: "https://res.cloudinary.com/demo/image/upload/green-shirt.png",
          previewUrl: null,
          status: "DRAFT",
          owned: false,
          equipped: false,
          createdAt: "2026-06-10T00:00:00Z",
          updatedAt: "2026-06-10T00:00:00Z",
        }}
      />,
    );

    expect(screen.getByText("Replace image (optional)")).toBeInTheDocument();
    expect(screen.getByText("Current Cloudinary image")).toBeInTheDocument();
  });

  it("preselects SET and explains the complete outfit import", () => {
    render(<AvatarItemForm defaultCategory="SET" submitting={false} onSubmit={vi.fn()} />);

    expect(screen.getByText("SET")).toBeInTheDocument();
    expect(screen.getByText(/complete shirt, pants, and hat outfit/i)).toBeInTheDocument();
  });
});
