"use client";

import { useRef, type ClipboardEvent, type KeyboardEvent } from "react";

export interface OtpCodeInputProps {
  value: string;
  onChange: (nextValue: string) => void;
  legend: string;
  digitLabelPrefix: string;
  disabled?: boolean;
  hasError?: boolean;
}

const LENGTH = 6;

export function OtpCodeInput({
  value,
  onChange,
  legend,
  digitLabelPrefix,
  disabled = false,
  hasError = false,
}: OtpCodeInputProps) {
  const inputRefs = useRef<Array<HTMLInputElement | null>>([]);
  const digits = Array.from({ length: LENGTH }, (_, i) => value[i] ?? "");

  function focusIndex(index: number) {
    const clamped = Math.max(0, Math.min(LENGTH - 1, index));
    inputRefs.current[clamped]?.focus();
    inputRefs.current[clamped]?.select();
  }

  function handleDigitChange(index: number, raw: string) {
    const cleaned = raw.replace(/\D/g, "");
    if (!cleaned) {
      const next = [...digits];
      next[index] = "";
      onChange(next.join(""));
      return;
    }

    // Handle multi-digit paste/autofill into one cell
    if (cleaned.length > 1) {
      const merged = (
        value.slice(0, index) + cleaned
      )
        .replace(/\D/g, "")
        .slice(0, LENGTH);
      onChange(merged);
      focusIndex(Math.min(LENGTH - 1, merged.length));
      return;
    }

    const next = [...digits];
    next[index] = cleaned[0];
    onChange(next.join(""));
    if (index < LENGTH - 1) {
      focusIndex(index + 1);
    }
  }

  function handleKeyDown(index: number, event: KeyboardEvent<HTMLInputElement>) {
    if (event.key === "Backspace") {
      if (!digits[index] && index > 0) {
        event.preventDefault();
        const next = [...digits];
        next[index - 1] = "";
        onChange(next.join(""));
        focusIndex(index - 1);
      }
      return;
    }
    if (event.key === "ArrowLeft" && index > 0) {
      event.preventDefault();
      focusIndex(index - 1);
    }
    if (event.key === "ArrowRight" && index < LENGTH - 1) {
      event.preventDefault();
      focusIndex(index + 1);
    }
  }

  function handlePaste(event: ClipboardEvent<HTMLInputElement>) {
    const pasted = event.clipboardData.getData("text").replace(/\D/g, "");
    if (!pasted) return;
    event.preventDefault();
    const nextValue = pasted.slice(0, LENGTH);
    onChange(nextValue);
    focusIndex(Math.min(LENGTH - 1, nextValue.length - 1));
  }

  return (
    <fieldset className="space-y-2">
      <legend className="text-sm font-bold text-ink">{legend}</legend>
      <div className="flex flex-wrap gap-1.5 sm:gap-2.5">
        {digits.map((digit, index) => (
          <input
            key={index}
            ref={(el) => {
              inputRefs.current[index] = el;
            }}
            type="text"
            inputMode="numeric"
            pattern="[0-9]*"
            maxLength={6}
            autoComplete={index === 0 ? "one-time-code" : "off"}
            disabled={disabled}
            value={digit}
            aria-label={`${digitLabelPrefix} ${index + 1} / ${LENGTH}`}
            aria-invalid={hasError ? true : undefined}
            onChange={(e) => handleDigitChange(index, e.target.value)}
            onKeyDown={(e) => handleKeyDown(index, e)}
            onPaste={handlePaste}
            className={`h-12 w-10 rounded-xl border bg-surface text-center font-mono text-xl font-extrabold text-ink sm:h-14 sm:w-12 sm:text-2xl ${
              hasError ? "border-scam-border" : "border-border-strong"
            }`}
          />
        ))}
      </div>
    </fieldset>
  );
}
