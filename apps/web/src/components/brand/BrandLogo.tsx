import Image from "next/image";

export function BrandLogo() {
  return (
    <span className="edify-brand-mark" aria-hidden="true">
      <Image
        className="edify-brand-mark-image"
        src="/Logo.png"
        alt=""
        width={900}
        height={900}
        priority
      />
    </span>
  );
}
