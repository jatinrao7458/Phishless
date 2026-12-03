import { createClient, type SupabaseClient } from "@supabase/supabase-js";
import type { LanguageCode, Profile, UserRole } from "@/types";
import type {
  AuthProviderAdapter,
  AuthResult,
  AuthSession,
  SignInInput,
  SignUpInput,
} from "./types";

let cachedClient: SupabaseClient | null = null;

function getSupabaseClient(): SupabaseClient | null {
  if (cachedClient) return cachedClient;

  // Browser-safe public keys only — never reference secret/service keys
  const url = process.env.NEXT_PUBLIC_SUPABASE_URL;
  const anonKey = process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY;

  if (!url || !anonKey) {
    return null;
  }

  cachedClient = createClient(url, anonKey);
  return cachedClient;
}

function normalizeRole(value: unknown): UserRole {
  return value === "supervisor" ? "supervisor" : "member";
}

function normalizeLanguage(value: unknown): LanguageCode {
  return value === "hi" ? "hi" : "en";
}

async function fetchOrFallbackProfile(
  client: SupabaseClient,
  userId: string,
  metadata?: Record<string, unknown>
): Promise<Profile> {
  const { data } = await client
    .from("profiles")
    .select("id, name, role, language")
    .eq("id", userId)
    .maybeSingle();

  if (data) {
    return {
      id: String(data.id),
      name: String(data.name ?? "Family User"),
      role: normalizeRole(data.role),
      language: normalizeLanguage(data.language),
    };
  }

  return {
    id: userId,
    name:
      typeof metadata?.name === "string" && metadata.name.trim()
        ? metadata.name
        : "Family User",
    role: normalizeRole(metadata?.role),
    language: normalizeLanguage(metadata?.language),
  };
}

export const supabaseAuthProvider: AuthProviderAdapter = {
  async signIn({ email, password }: SignInInput): Promise<AuthResult> {
    const client = getSupabaseClient();
    if (!client) {
      return { session: null, profile: null, errorCode: "config_missing" };
    }

    const { data, error } = await client.auth.signInWithPassword({
      email: email.trim(),
      password,
    });

    if (error || !data.user) {
      // Never disclose whether the email exists
      return {
        session: null,
        profile: null,
        errorCode: "invalid_credentials",
      };
    }

    const profile = await fetchOrFallbackProfile(
      client,
      data.user.id,
      data.user.user_metadata
    );

    const session: AuthSession = {
      userId: data.user.id,
      email: data.user.email ?? email.trim(),
      role: profile.role,
    };

    return { session, profile, errorCode: null };
  },

  async signUp({
    name,
    email,
    password,
    language,
    role,
  }: SignUpInput): Promise<AuthResult> {
    const client = getSupabaseClient();
    if (!client) {
      return { session: null, profile: null, errorCode: "config_missing" };
    }

    const cleanName = name.trim();
    const { data, error } = await client.auth.signUp({
      email: email.trim(),
      password,
      options: {
        data: {
          name: cleanName,
          role,
          language,
        },
      },
    });

    if (error || !data.user) {
      // Generic message — never reveal whether an email is already registered
      return { session: null, profile: null, errorCode: "signup_failed" };
    }

    await client.from("profiles").upsert({
      id: data.user.id,
      name: cleanName,
      role,
      language,
    });

    const profile: Profile = {
      id: data.user.id,
      name: cleanName,
      role,
      language,
    };

    const session: AuthSession | null = data.session
      ? {
          userId: data.user.id,
          email: data.user.email ?? email.trim(),
          role,
        }
      : null;

    return { session, profile, errorCode: null };
  },

  async signOut(): Promise<void> {
    const client = getSupabaseClient();
    if (!client) return;
    await client.auth.signOut();
  },

  async getSession(): Promise<AuthSession | null> {
    const client = getSupabaseClient();
    if (!client) return null;

    const { data } = await client.auth.getSession();
    const user = data.session?.user;
    if (!user) return null;

    const profile = await fetchOrFallbackProfile(
      client,
      user.id,
      user.user_metadata
    );

    return {
      userId: user.id,
      email: user.email ?? "",
      role: profile.role,
    };
  },

  async getProfile(): Promise<Profile | null> {
    const client = getSupabaseClient();
    if (!client) return null;

    const { data } = await client.auth.getUser();
    if (!data.user) return null;

    return fetchOrFallbackProfile(
      client,
      data.user.id,
      data.user.user_metadata
    );
  },
};
