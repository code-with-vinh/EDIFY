"use client";

import { ConfigProvider } from "antd";

import { PlacementMission } from "@/components/placement/PlacementMission";
import { edifyTheme } from "@/lib/brand-theme";

export default function PlacementPage() {
  return (
    <ConfigProvider theme={edifyTheme}>
      <main className="placement-page">
        <div className="placement-shell">
          <PlacementMission />
        </div>
      </main>
    </ConfigProvider>
  );
}
