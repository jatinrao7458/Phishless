import type { Profile } from "@/types";
import type {
  AuthProviderAdapter,
  AuthResult,
  AuthSession,
  SignInInput,
  SignUpInput,
} from "./types";

export const MOCK_SESSION_COOKIE = "phishless_mock_session";
const MOCK_STORAGE_KEY = "phishless_mock_auth_v1";
const MOCK_SIGNUPS_KEY = "phishless_mock_signups_v1";

interface StoredMockAccount {
  id: string;
  email: string;
  name: string;
  role: Profile["role"];
  language: Profile["language"];
}

/**
 * Two illustrative mock accounts matching data/mock/members.ts so the app
 * works cleanly without a backend when NEXT_PUBLIC_USE_MOCK=true.
 */
export const MOCK_DEMO_ACCOUNTS: StoredMockAccount[] = [
  {
    id: "sup_guardian_1",
    email: "guardian@phishless.example",
    name: "Aarav (Guardian)",
    role: "supervisor",
    language: "en",
  },
  {
    id: "mem_maa",
    email: "member@phishless.example",
    name: "Asha (Maa)",
    role: "member",
    language: "hi",
  },
];

function isBrowser(): boolean {
  return typeof window !== "undefined";
}

function writeSessionCookie(account: StoredMockAccount | null) {
  if (typeof document === "undefined") return;
  if (!account) {
    document.cookie = `${MOCK_SESSION_COOKIE}=; Path=/; Max-Age=0; SameSite=Lax`;
    return;
  }
  const payload = encodeURIComponent(
    JSON.stringify({ id: account.id, role: account.role })
  );
  document.cookie = `${MOCK_SESSION_COOKIE}=${payload}; Path=/; Max-Age=86400; SameSite=Lax`;
}

function readStoredSession(): StoredMockAccount | null {
  if (!isBrowser()) return null;
  try {
    const raw = window.localStorage.getItem(MOCK_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as StoredMockAccount;
    if (!parsed?.id || !parsed?.role || !parsed?.email) return null;
    return parsed;
  } catch {
    return null;
  }
}

function writeStoredSession(account: StoredMockAccount | null) {
  if (!isBrowser()) return;
  try {
    if (!account) {
      window.localStorage.removeItem(MOCK_STORAGE_KEY);
    } else {
      window.localStorage.setItem(MOCK_STORAGE_KEY, JSON.stringify(account));
    }
  } catch {
    // Ignore storage restrictions
  }
  writeSessionCookie(account);
}

function readExtraSignups(): StoredMockAccount[] {
  if (!isBrowser()) return [];
  try {
    const raw = window.localStorage.getItem(MOCK_SIGNUPS_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw) as StoredMockAccount[];
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function saveExtraSignup(account: StoredMockAccount) {
  if (!isBrowser()) return;
  try {
    const existing = readExtraSignups().filter(
      (a) => a.email.toLowerCase() !== account.email.toLowerCase()
    );
    window.localStorage.setItem(
      MOCK_SIGNUPS_KEY,
      JSON.stringify([...existing, account])
    );
  } catch {
    // Ignore storage restrictions
  }
}

function toProfile(account: StoredMockAccount): Profile {
  return {
    id: account.id,
    name: account.name,
    role: account.role,
    language: account.language,
    is_illustrative: true,
  };
}

function toSession(account: StoredMockAccount): AuthSession {
  return {
    userId: account.id,
    email: account.email,
    role: account.role,
  };
}

export const mockAuthProvider: AuthProviderAdapter = {
  async signIn({ email, password }: SignInInput): Promise<AuthResult> {
    const normalizedEmail = email.trim().toLowerCase();
    if (!normalizedEmail || password.trim().length < 6) {
      return {
        session: null,
        profile: null,
        errorCode: "invalid_credentials",
      };
    }

    const allAccounts = [...MOCK_DEMO_ACCOUNTS, ...readExtraSignups()];
    const matched = allAccounts.find(
      (acc) => acc.email.toLowerCase() === normalizedEmail
    );

    // Return the same generic error whether the email exists or password fails
    if (!matched) {
      return {
        session: null,
        profile: null,
        errorCode: "invalid_credentials",
      };
    }

    writeStoredSession(matched);
    return {
      session: toSession(matched),
      profile: toProfile(matched),
      errorCode: null,
    };
  },

  async signUp({
    name,
    email,
    password,
    language,
    role,
  }: SignUpInput): Promise<AuthResult> {
    const cleanName = name.trim();
    const normalizedEmail = email.trim().toLowerCase();

    if (!cleanName || !normalizedEmail.includes("@") || password.length < 8) {
      return {
        session: null,
        profile: null,
        errorCode: "signup_failed",
      };
    }

    const allAccounts = [...MOCK_DEMO_ACCOUNTS, ...readExtraSignups()];
    const alreadyExists = allAccounts.some(
      (acc) => acc.email.toLowerCase() === normalizedEmail
    );

    // Never reveal whether the email is already registered
    if (alreadyExists) {
      return {
        session: null,
        profile: null,
        errorCode: "signup_failed",
      };
    }

    const created: StoredMockAccount = {
      id: `${role === "supervisor" ? "sup" : "mem"}_mock_${Date.now()}`,
      email: normalizedEmail,
      name: cleanName,
      role,
      language,
    };

    saveExtraSignup(created);
    writeStoredSession(created);

    return {
      session: toSession(created),
      profile: toProfile(created),
      errorCode: null,
    };
  },

  async signOut(): Promise<void> {
    writeStoredSession(null);
  },

  async getSession(): Promise<AuthSession | null> {
    const stored = readStoredSession();
    return stored ? toSession(stored) : null;
  },

  async getProfile(): Promise<Profile | null> {
    const stored = readStoredSession();
    return stored ? toProfile(stored) : null;
  },
};
