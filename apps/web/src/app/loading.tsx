"use client";

import { Skeleton } from "antd";

export default function Loading() {
  return (
    <main
      style={{
        width: "min(1040px, calc(100% - 32px))",
        margin: "40px auto",
      }}
    >
      <section aria-busy="true" aria-live="polite">
        <Skeleton active paragraph={{ rows: 6 }} title={{ width: "36%" }} />
      </section>
    </main>
  );
}
