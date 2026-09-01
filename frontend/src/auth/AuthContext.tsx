"use client";

import { createContext, useCallback, useEffect, useState, ReactNode } from "react";
import { useRouter } from "next/navigation";
import { getAccessToken, setAccessToken } from "@/services/apiClient";
import { login as loginRequest } from "@/services/authService";

interface AuthState {
  username: string | null;
  permissions: string[];
  isAuthenticated: boolean;
  loading: boolean;
  login: (username: string, password: string) => Promise<void>;
  logout: () => void;
  hasPermission: (code: string) => boolean;
}

const SESSION_KEY = "wms_session";

export const AuthContext = createContext<AuthState | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [username, setUsername] = useState<string | null>(null);
  const [permissions, setPermissions] = useState<string[]>([]);
  const [loading, setLoading] = useState(true);
  const router = useRouter();

  useEffect(() => {
    // Deliberate one-time sync from localStorage (a client-only external
    // source) after mount, so server and first-client-render markup match
    // and React doesn't hit a hydration mismatch. This is the standard
    // "read client-only storage after mount" pattern, not a derived-state
    // anti-pattern - eslint-disable is intentional here.
    /* eslint-disable react-hooks/set-state-in-effect */
    const token = getAccessToken();
    const raw = typeof window !== "undefined" ? window.localStorage.getItem(SESSION_KEY) : null;
    if (token && raw) {
      const session = JSON.parse(raw) as { username: string; permissions: string[] };
      setUsername(session.username);
      setPermissions(session.permissions);
    }
    setLoading(false);
    /* eslint-enable react-hooks/set-state-in-effect */
  }, []);

  const login = useCallback(async (u: string, password: string) => {
    const response = await loginRequest(u, password);
    setAccessToken(response.accessToken);
    window.localStorage.setItem(
      SESSION_KEY,
      JSON.stringify({ username: response.username, permissions: response.permissions })
    );
    setUsername(response.username);
    setPermissions(response.permissions);
  }, []);

  const logout = useCallback(() => {
    setAccessToken(null);
    window.localStorage.removeItem(SESSION_KEY);
    setUsername(null);
    setPermissions([]);
    router.push("/login");
  }, [router]);

  const hasPermission = useCallback((code: string) => permissions.includes(code), [permissions]);

  return (
    <AuthContext.Provider
      value={{
        username,
        permissions,
        isAuthenticated: !!username,
        loading,
        login,
        logout,
        hasPermission,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}
