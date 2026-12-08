import { ShieldIcon } from "../common/Icons";

export default function Brand({ size = "md" }) {
  return (
    <div className={`brand brand--${size}`}>
      <span className="brand__mark" aria-hidden="true">
        <ShieldIcon size={size === "lg" ? 26 : 18} />
      </span>
      <span className="brand__name">
        Prompt<span>Shield</span>
      </span>
    </div>
  );
}
