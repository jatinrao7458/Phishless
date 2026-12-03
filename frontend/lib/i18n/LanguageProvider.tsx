"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useSyncExternalStore,
  type ReactNode,
} from "react";
import type { LanguageCode } from "@/types";
import { enDictionary } from "./en";
import { hiDictionary } from "./hi";
import type { Dictionary } from "./types";

const STORAGE_KEY = "phishless-lang";
const LANG_EVENT = "phishless-lang-change";

const DICTIONARIES: Record<LanguageCode, Dictionary> = {
  en: enDictionary,
  hi: hiDictionary,
};

function readLanguage(): LanguageCode {
  if (typeof window === "undefined") return "en";
  try {
    const saved = window.localStorage.getItem(STORAGE_KEY);
    return saved === "hi" ? "hi" : "en";
  } catch {
    return "en";
  }
}

function subscribeLanguage(onStoreChange: () => void) {
  window.addEventListener(LANG_EVENT, onStoreChange);
  window.addEventListener("storage", onStoreChange);
  return () => {
    window.removeEventListener(LANG_EVENT, onStoreChange);
    window.removeEventListener("storage", onStoreChange);
  };
}

interface LanguageContextValue {
  language: LanguageCode;
  t: Dictionary;
  setLanguage: (lang: LanguageCode) => void;
  toggleLanguage: () => void;
}

const LanguageContext = createContext<LanguageContextValue | null>(null);

export function LanguageProvider({ children }: { children: ReactNode }) {
  const language = useSyncExternalStore<LanguageCode>(
    subscribeLanguage,
    readLanguage,
    () => "en"
  );

  useEffect(() => {
    document.documentElement.lang = language;
  }, [language]);

  const setLanguage = useCallback((lang: LanguageCode) => {
    try {
      window.localStorage.setItem(STORAGE_KEY, lang);
    } catch {
      // Ignore storage restrictions
    }
    window.dispatchEvent(new Event(LANG_EVENT));
  }, []);

  const toggleLanguage = useCallback(() => {
    const next: LanguageCode = readLanguage() === "en" ? "hi" : "en";
    setLanguage(next);
  }, [setLanguage]);

  return (
    <LanguageContext.Provider
      value={{
        language,
        t: DICTIONARIES[language],
        setLanguage,
        toggleLanguage,
      }}
    >
      {children}
    </LanguageContext.Provider>
  );
}

export function useLanguage() {
  const ctx = useContext(LanguageContext);
  if (!ctx) {
    throw new Error("useLanguage must be used within LanguageProvider");
  }
  return ctx;
}
