import type { Profile, UserRole } from "@/types";
import { mockAuthProvider } from "./mockProvider";
import { supabaseAuthProvider } from "./supabaseProvider";
import type {
  AuthProviderAdapter,
  AuthResult,
  AuthSession,
  SignInInput,
  SignUpInput,
} from "./types";

export function isMockAuthEnabled(): boolean {
  return process.env.NEXT_PUBLIC_USE_MOCK !== "false";
}

function getProvider(): AuthProviderAdapter {
  return isMockAuthEnabled() ? mockAuthProvider : supabaseAuthProvider;
}

export function getDashboardPathForRole(role: UserRole): string {
  return role === "supervisor" ? "/dashboard/guardian" : "/dashboard/member";
}

export async function signIn(input: SignInInput): Promise<AuthResult> {
  return getProvider().signIn(input);
}

export async function signUp(input: SignUpInput): Promise<AuthResult> {
  return getProvider().signUp(input);
}

export async function signOut(): Promise<void> {
  return getProvider().signOut();
}

export async function getSession(): Promise<AuthSession | null> {
  return getProvider().getSession();
}

export async function getProfile(): Promise<Profile | null> {
  return getProvider().getProfile();
}

export type {
  AuthErrorCode,
  AuthResult,
  AuthSession,
  SignInInput,
  SignUpInput,
} from "./types";
