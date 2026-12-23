// src/auth/AuthProvider.tsx
import { useEffect, useState, type ReactNode } from 'react';
import { type User, type RegisterData, login, register, logout, getUser } from '@/services/auth.service';
import { getProfile } from '@/services/user.service';
import { SESSION_ENDED } from '@/lib/axios';
import { AuthContext } from './context';

export const AuthProvider = ({ children }: { children: ReactNode }) => {
  // The session is in storage, so it is known on the first render: no loading pass.
  const [user, setUser] = useState<User | null>(getUser);

  // The API refused the refresh cookie for good: the screens must stop showing a member who is no longer one.
  useEffect(() => {
    const onEnded = () => setUser(null);
    window.addEventListener(SESSION_ENDED, onEnded);
    return () => window.removeEventListener(SESSION_ENDED, onEnded);
  }, []);

  const handleLogin = async (email: string, password: string) => {
    const res = await login(email, password);
    
    // Always fetch full profile after login to ensure profile_picture is available
    try {
      const fullProfile = await getProfile();
      localStorage.setItem('user', JSON.stringify(fullProfile));
      setUser(fullProfile);
    } catch (error) {
      console.error('Failed to fetch full profile:', error);
      setUser(res.user);
    }
    
    return res;
  };

  const handleRegister = async (userData: RegisterData) => {
    return await register(userData);
  };

  const handleLogout = async () => {
    try {
      await logout();
    } catch (error) {
      console.error('Logout error:', error);
    }
    setUser(null);
  };

  const refreshUser = () => {
    const storedUser = getUser();
    if (storedUser) {
      setUser(storedUser);
    }
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        login: handleLogin,
        register: handleRegister,
        logout: handleLogout,
        refreshUser,
        isAuthenticated: !!user,
        isLoading: false,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};