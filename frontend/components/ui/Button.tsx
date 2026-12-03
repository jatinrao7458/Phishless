import type { ButtonHTMLAttributes, ReactNode } from "react";

type ButtonVariant = "primary" | "secondary" | "outline" | "ghost";
type ButtonSize = "sm" | "md" | "lg";

const variantStyles: Record<ButtonVariant, string> = {
  primary:
    "bg-brand text-brand-fg hover:bg-brand-hover border border-transparent shadow-xs",
  secondary:
    "bg-surface-muted text-ink hover:bg-surface-subtle border border-border",
  outline:
    "bg-surface text-ink hover:bg-surface-muted border border-border-strong",
  ghost:
    "bg-transparent text-ink-secondary hover:bg-surface-muted hover:text-ink border border-transparent",
};

const sizeStyles: Record<ButtonSize, string> = {
  sm: "min-h-10 px-3.5 py-2 text-sm rounded-lg gap-1.5",
  md: "min-h-11 px-5 py-2.5 text-base rounded-xl gap-2",
  lg: "min-h-12 px-6 py-3 text-base rounded-xl gap-2.5",
};

export interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant;
  size?: ButtonSize;
  children: ReactNode;
}

export function Button({
  variant = "primary",
  size = "md",
  className = "",
  type = "button",
  children,
  ...props
}: ButtonProps) {
  return (
    <button
      type={type}
      className={`inline-flex items-center justify-center font-semibold transition-colors cursor-pointer disabled:opacity-55 disabled:cursor-not-allowed select-none ${variantStyles[variant]} ${sizeStyles[size]} ${className}`}
      {...props}
    >
      {children}
    </button>
  );
}
