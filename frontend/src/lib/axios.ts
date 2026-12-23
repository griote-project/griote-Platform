// src/lib/axios.ts
import axios from "axios";

import { isExpiring, tokenExpiresAt } from "./session";

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "http://localhost:3000/api",
  withCredentials: true,
});

/** Fired when the session is really over (the refresh cookie is gone or refused), so the UI can let go of the user. */
export const SESSION_ENDED = "griote:session-ended";

const isRefreshCall = (url?: string) => !!url?.includes("/auth/refresh");

let inFlight: Promise<string> | null = null;

function endSession() {
  localStorage.removeItem("accessToken");
  localStorage.removeItem("user");
  window.dispatchEvent(new Event(SESSION_ENDED));
}

async function requestNewToken(): Promise<string> {
  const res = await api.post("/auth/refresh");
  const token = res.data.accessToken as string;
  localStorage.setItem("accessToken", token);
  if (res.data.user) localStorage.setItem("user", JSON.stringify(res.data.user));
  return token;
}

/**
 * One refresh at a time, whatever the number of requests that need it and the number of tabs open:
 * a refresh token turns over at each use, so parallel refreshes are what used to sign people out.
 * Only a refusal from the API ends the session; a lost connection or a server error leaves it as it is.
 */
export function refreshSession(): Promise<string> {
  inFlight ??= (async () => {
    const before = localStorage.getItem("accessToken");
    const run = async () => {
      // Another tab may have refreshed while this one waited for its turn.
      const current = localStorage.getItem("accessToken");
      if (current && current !== before && !isExpiring(current, 10_000)) return current;
      return requestNewToken();
    };
    try {
      return await (navigator.locks ? navigator.locks.request("griote-session-refresh", run) : run());
    } catch (error) {
      const status = (error as { response?: { status?: number } })?.response?.status;
      if (status === 401 || status === 403) endSession();
      throw error;
    }
  })().finally(() => {
    inFlight = null;
  });
  return inFlight;
}

api.interceptors.request.use(async (config) => {
  let token = localStorage.getItem("accessToken");

  if (token && config.url && !isRefreshCall(config.url)) {
    // An expired token makes even a public route answer 401: renew it first, or go without.
    if (isExpiring(token, 5_000)) {
      token = await refreshSession().catch(() => null);
    }
    if (token) config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;

    if (
      error.response?.status === 401 &&
      originalRequest &&
      !originalRequest._retry &&
      !isRefreshCall(originalRequest.url)
    ) {
      originalRequest._retry = true;

      // A visitor who never signed in just gets the refusal.
      if (!localStorage.getItem("accessToken")) return Promise.reject(error);

      try {
        const token = await refreshSession();
        originalRequest.headers.Authorization = `Bearer ${token}`;
        return api(originalRequest);
      } catch {
        return Promise.reject(error);
      }
    }

    return Promise.reject(error);
  }
);

const RENEW_AHEAD_MS = 2 * 60_000;

/** Renews the access token shortly before it expires, and when the tab or the connection comes back. */
export function keepSessionAlive() {
  let timer: number | undefined;

  const renewIfDue = () => {
    const token = localStorage.getItem("accessToken");
    if (token && isExpiring(token, RENEW_AHEAD_MS)) refreshSession().catch(() => undefined);
  };

  const schedule = () => {
    window.clearTimeout(timer);
    const expiresAt = tokenExpiresAt(localStorage.getItem("accessToken"));
    if (expiresAt === null) return;
    timer = window.setTimeout(() => {
      if (document.visibilityState === "visible") renewIfDue();
      schedule();
    }, Math.max(15_000, expiresAt - RENEW_AHEAD_MS - Date.now()));
  };

  document.addEventListener("visibilitychange", () => {
    if (document.visibilityState === "visible") {
      renewIfDue();
      schedule();
    }
  });
  window.addEventListener("online", renewIfDue);
  window.addEventListener("storage", (event) => event.key === "accessToken" && schedule());
  renewIfDue();
  schedule();
}

export default api;
