"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
  type ReactNode,
} from "react";
import { useLanguage } from "@/lib/i18n";
import type { Profile } from "@/types";
import {
  getProfile,
  getSession,
  signIn as authSignIn,
  signOut as authSignOut,
  signUp as authSignUp,
  type AuthResult,
  type AuthSession,
  type SignInInput,
  type SignUpInput,
} from "./index";

interface AuthContextValue {
  session: AuthSession | null;
  profile: Profile | null;
  loading: boolean;
  signIn: (input: SignInInput) => Promise<AuthResult>;
  signUp: (input: SignUpInput) => Promise<AuthResult>;
  signOut: () => Promise<void>;
  refreshAuth: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const { setLanguage } = useLanguage();
  const [session, setSession] = useState<AuthSession | null>(null);
  const [profile, setProfile] = useState<Profile | null>(null);
  const [loading, setLoading] = useState(true);

  const refreshAuth = useCallback(async () => {
    try {
      const [nextSession, nextProfile] = await Promise.all([
        getSession(),
        getProfile(),
      ]);
      setSession(nextSession);
      setProfile(nextProfile);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const [nextSession, nextProfile] = await Promise.all([
          getSession(),
          getProfile(),
        ]);
        if (!active) return;
        setSession(nextSession);
        setProfile(nextProfile);
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, []);

  const handleSignIn = useCallback(
    async (input: SignInInput): Promise<AuthResult> => {
      const result = await authSignIn(input);
      if (!result.errorCode && result.session && result.profile) {
        setSession(result.session);
        setProfile(result.profile);
        setLanguage(result.profile.language);
      }
      return result;
    },
    [setLanguage]
  );

  const handleSignUp = useCallback(
    async (input: SignUpInput): Promise<AuthResult> => {
      const result = await authSignUp(input);
      if (!result.errorCode && result.session && result.profile) {
        setSession(result.session);
        setProfile(result.profile);
        setLanguage(result.profile.language);
      }
      return result;
    },
    [setLanguage]
  );

  const handleSignOut = useCallback(async () => {
    await authSignOut();
    setSession(null);
    setProfile(null);
  }, []);

  return (
    <AuthContext.Provider
      value={{
        session,
        profile,
        loading,
        signIn: handleSignIn,
        signUp: handleSignUp,
        signOut: handleSignOut,
        refreshAuth,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth must be used within AuthProvider");
  }
  return ctx;
}
