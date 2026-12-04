import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { User, Role, LoginCredentials } from '@/types/auth.types';
import { authApi } from '@/services/api/auth.api';
import { storage } from '@/utils/storage';
import { toast } from 'sonner';

interface AuthContextType {
  user: User | null;
  token: string | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (credentials: LoginCredentials) => Promise<void>;
  logout: () => Promise<void>;
  logoutAll: () => Promise<void>;
  hasRole: (role: Role) => boolean;
  hasAnyRole: (roles: Role[]) => boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<User | null>(() => storage.getUser<User>());
  const [token, setToken] = useState<string | null>(() => storage.getToken());
  const [isLoading, setIsLoading] = useState<boolean>(true);

  useEffect(() => {
    let isMounted = true;

    async function restoreSession() {
      const storedToken = storage.getToken();
      if (storedToken) {
        try {
          const currentUser = await authApi.getCurrentUser();
          if (isMounted) {
            setUser(currentUser);
            storage.setUser(currentUser);
          }
          return;
        } catch {
          // Fall through to refresh cookie check
        }
      }

      try {
        const refreshed = await authApi.refresh();
        if (isMounted && refreshed?.tokens?.accessToken) {
          storage.setToken(refreshed.tokens.accessToken);
          storage.setUser(refreshed.user);
          setToken(refreshed.tokens.accessToken);
          setUser(refreshed.user);
        }
      } catch {
        storage.clearAll();
        if (isMounted) {
          setUser(null);
          setToken(null);
        }
      } finally {
        if (isMounted) setIsLoading(false);
      }
    }

    restoreSession();

    const handleUnauthorized = () => {
      setUser(null);
      setToken(null);
      storage.clearAll();
      toast.error('Session expired. Please sign in to continue.');
    };

    window.addEventListener('hcm:unauthorized', handleUnauthorized);

    return () => {
      isMounted = false;
      window.removeEventListener('hcm:unauthorized', handleUnauthorized);
    };
  }, []);

  const login = useCallback(async (credentials: LoginCredentials) => {
    setIsLoading(true);
    try {
      const response = await authApi.login(credentials);
      const accessToken = response.tokens.accessToken;
      const authenticatedUser = response.user;

      storage.setToken(accessToken);
      storage.setUser(authenticatedUser);

      setToken(accessToken);
      setUser(authenticatedUser);
      toast.success(`Welcome back, ${authenticatedUser.firstName}!`);
    } finally {
      setIsLoading(false);
    }
  }, []);

  const logout = useCallback(async () => {
    setIsLoading(true);
    try {
      await authApi.logout();
    } finally {
      storage.clearAll();
      setUser(null);
      setToken(null);
      setIsLoading(false);
      toast.info('Signed out securely');
    }
  }, []);

  const logoutAll = useCallback(async () => {
    setIsLoading(true);
    try {
      await authApi.logoutAll();
    } finally {
      storage.clearAll();
      setUser(null);
      setToken(null);
      setIsLoading(false);
      toast.info('All active sessions have been revoked');
    }
  }, []);

  const hasRole = useCallback(
    (role: Role): boolean => {
      if (!user) return false;
      if (user.role === role) return true;
      return Array.isArray(user.roles) && user.roles.includes(role);
    },
    [user]
  );

  const hasAnyRole = useCallback(
    (roles: Role[]): boolean => {
      if (!user) return false;
      return roles.some((r) => hasRole(r));
    },
    [user, hasRole]
  );

  const isAuthenticated = Boolean(user && token);

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        isAuthenticated,
        isLoading,
        login,
        logout,
        logoutAll,
        hasRole,
        hasAnyRole,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth(): AuthContextType {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
