const base = {
  width: 18,
  height: 18,
  viewBox: "0 0 24 24",
  fill: "none",
  stroke: "currentColor",
  strokeWidth: 1.8,
  strokeLinecap: "round",
  strokeLinejoin: "round",
  "aria-hidden": true,
  focusable: false,
};

const make = (paths) =>
  function Icon({ size, ...props }) {
    return (
      <svg {...base} {...(size ? { width: size, height: size } : {})} {...props}>
        {paths}
      </svg>
    );
  };

export const ShieldIcon = make(
  <>
    <path d="M12 3l8 3v6c0 5-3.4 8.6-8 10-4.6-1.4-8-5-8-10V6l8-3z" />
    <path d="M8.5 12l2.5 2.5 4.5-5" />
  </>
);
export const ShieldOffIcon = make(
  <>
    <path d="M12 3l8 3v6c0 1.6-.4 3-1 4.3M5.2 5.6L4 6v6c0 5 3.4 8.6 8 10 1.6-.5 3-1.3 4.2-2.3" />
    <path d="M3 3l18 18" />
  </>
);
export const PlusIcon = make(<path d="M12 5v14M5 12h14" />);
export const ChatIcon = make(<path d="M21 12a8 8 0 01-11.5 7.2L4 20l1-4.3A8 8 0 1121 12z" />);
export const SendIcon = make(<path d="M5 12l14-8-4 16-3.5-6.5L5 12zM11.5 13.5L19 4" />);
export const StopIcon = make(<rect x="6" y="6" width="12" height="12" rx="2" />);
export const CopyIcon = make(
  <>
    <rect x="9" y="9" width="11" height="11" rx="2" />
    <path d="M5 15V6a2 2 0 012-2h9" />
  </>
);
export const CheckIcon = make(<path d="M5 12.5l4.5 4.5L19 7.5" />);
export const SunIcon = make(
  <>
    <circle cx="12" cy="12" r="4" />
    <path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4" />
  </>
);
export const MoonIcon = make(<path d="M20 14.5A8 8 0 019.5 4 8 8 0 1020 14.5z" />);
export const MenuIcon = make(<path d="M4 7h16M4 12h16M4 17h16" />);
export const CloseIcon = make(<path d="M6 6l12 12M18 6L6 18" />);
export const TrashIcon = make(
  <>
    <path d="M4 7h16M10 11v6M14 11v6" />
    <path d="M6 7l1 12a2 2 0 002 2h6a2 2 0 002-2l1-12M9 7V4h6v3" />
  </>
);
export const EditIcon = make(<path d="M4 20h4L19 9l-4-4L4 16v4zM13.5 6.5l4 4" />);
export const LogoutIcon = make(
  <>
    <path d="M9 4H6a2 2 0 00-2 2v12a2 2 0 002 2h3" />
    <path d="M16 8l4 4-4 4M20 12H9" />
  </>
);
export const ChevronDownIcon = make(<path d="M6 9l6 6 6-6" />);
export const AlertIcon = make(
  <>
    <path d="M12 3l10 18H2L12 3z" />
    <path d="M12 10v5M12 18v.01" />
  </>
);
export const EyeIcon = make(
  <>
    <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z" />
    <circle cx="12" cy="12" r="3" />
  </>
);
export const RetryIcon = make(
  <>
    <path d="M4 12a8 8 0 0114-5.3L20 9" />
    <path d="M20 4v5h-5M20 12a8 8 0 01-14 5.3L4 15" />
    <path d="M4 20v-5h5" />
  </>
);
