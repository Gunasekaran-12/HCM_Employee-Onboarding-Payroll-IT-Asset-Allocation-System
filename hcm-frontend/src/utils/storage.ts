/**
 * In-memory token store for short-lived JWT access tokens.
 * Access tokens remain strictly in JavaScript memory to mitigate XSS token theft;
 * persistent sessions are restored via the backend HttpOnly refresh cookie (/api/v1/auth/refresh).
 */
let inMemoryAccessToken: string | null = null;
let inMemoryUserJson: string | null = null;

export const storage = {
  getToken(): string | null {
    return inMemoryAccessToken;
  },

  setToken(token: string): void {
    inMemoryAccessToken = token;
  },

  clearToken(): void {
    inMemoryAccessToken = null;
  },

  getUser<T>(): T | null {
    try {
      return inMemoryUserJson ? (JSON.parse(inMemoryUserJson) as T) : null;
    } catch {
      return null;
    }
  },

  setUser<T>(user: T): void {
    try {
      inMemoryUserJson = JSON.stringify(user);
    } catch {
      inMemoryUserJson = null;
    }
  },

  clearUser(): void {
    inMemoryUserJson = null;
  },

  clearAll(): void {
    this.clearToken();
    this.clearUser();
  },
};
