import { NextResponse, type NextRequest } from "next/server";

const MOCK_SESSION_COOKIE = "phishless_mock_session";

function parseMockRole(rawCookie?: string): "supervisor" | "member" | null {
  if (!rawCookie) return null;
  try {
    const parsed = JSON.parse(decodeURIComponent(rawCookie)) as {
      role?: string;
    };
    if (parsed.role === "supervisor" || parsed.role === "member") {
      return parsed.role;
    }
    return null;
  } catch {
    return null;
  }
}

export function proxy(request: NextRequest) {
  // Server-level redirect enforcement when mock mode is active.
  // In live Supabase mode (NEXT_PUBLIC_USE_MOCK=false), RoleGuard handles client session checks cleanly.
  if (process.env.NEXT_PUBLIC_USE_MOCK === "false") {
    return NextResponse.next();
  }

  const { pathname } = request.nextUrl;
  const role = parseMockRole(request.cookies.get(MOCK_SESSION_COOKIE)?.value);

  if (pathname.startsWith("/dashboard")) {
    if (!role) {
      return NextResponse.redirect(new URL("/login", request.url));
    }

    const expectedPath =
      role === "supervisor" ? "/dashboard/guardian" : "/dashboard/member";

    if (
      pathname === "/dashboard" ||
      (role === "supervisor" && pathname.startsWith("/dashboard/member")) ||
      (role === "member" && pathname.startsWith("/dashboard/guardian"))
    ) {
      return NextResponse.redirect(new URL(expectedPath, request.url));
    }
  }

  if (pathname === "/login" && role) {
    const targetPath =
      role === "supervisor" ? "/dashboard/guardian" : "/dashboard/member";
    return NextResponse.redirect(new URL(targetPath, request.url));
  }

  return NextResponse.next();
}

export const config = {
  matcher: ["/dashboard/:path*", "/login"],
};
