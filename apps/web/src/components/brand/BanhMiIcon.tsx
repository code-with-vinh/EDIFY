import React from "react";

type BanhMiIconProps = {
  size?: number;
  className?: string;
};

export function BanhMiIcon({ size = 24, className }: BanhMiIconProps) {
  return (
    <img
      src="/currency.png"
      alt="Bánh Mì"
      width={size}
      height={size}
      className={className}
      style={{
        display: "inline-block",
        verticalAlign: "middle",
        objectFit: "contain",
        flexShrink: 0,
      }}
    />
  );
}
