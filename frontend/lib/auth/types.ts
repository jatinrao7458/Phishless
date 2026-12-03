import type { LanguageCode, Profile, UserRole } from "@/types";

export interface AuthSession {
  userId: string;
  email: string;
  role: UserRole;
}

export type AuthErrorCode =
  | "invalid_credentials"
  | "signup_failed"
  | "config_missing";

export interface SignInInput {
  email: string;
  password: string;
}

export interface SignUpInput {
  name: string;
  email: string;
  password: string;
  language: LanguageCode;
  role: UserRole;
}

export interface AuthResult {
  session: AuthSession | null;
  profile: Profile | null;
  errorCode: AuthErrorCode | null;
}

export interface AuthProviderAdapter {
  signIn: (input: SignInInput) => Promise<AuthResult>;
  signUp: (input: SignUpInput) => Promise<AuthResult>;
  signOut: () => Promise<void>;
  getSession: () => Promise<AuthSession | null>;
  getProfile: () => Promise<Profile | null>;
}
