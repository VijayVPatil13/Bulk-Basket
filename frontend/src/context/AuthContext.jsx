import React, { createContext, useContext, useState, useEffect } from 'react';
import { api } from '../api/client';

const AuthContext = createContext(null);

export const DEMO_USERS = [
  {
    label: 'Building Admin',
    role: 'ADMIN',
    email: 'admin@bulkbasket.com',
    password: 'Admin@123',
    sub: 'Flat ADMIN-01 • Palm Heights'
  },
  {
    label: 'Resident 1 (A-101)',
    role: 'RESIDENT',
    email: 'resident1@bulkbasket.com',
    password: 'Resident@123',
    sub: 'Alice Sharma • Flat A-101'
  },
  {
    label: 'Resident 2 (A-102)',
    role: 'RESIDENT',
    email: 'resident2@bulkbasket.com',
    password: 'Resident@123',
    sub: 'Bob Patel • Flat A-102'
  },
  {
    label: 'Resident 3 (B-201)',
    role: 'RESIDENT',
    email: 'resident3@bulkbasket.com',
    password: 'Resident@123',
    sub: 'Charlie Rao • Flat B-201'
  },
  {
    label: 'Vendor Partner',
    role: 'VENDOR',
    email: 'vendor@bulkbasket.com',
    password: 'Vendor@123',
    sub: 'FreshFarms Wholesale Ltd.'
  }
];

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(null);
  const [token, setToken] = useState(localStorage.getItem('bb_token'));
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const initializeAuth = () => {
      const storedToken = localStorage.getItem('bb_token');
      const storedUser = localStorage.getItem('bb_user');
      if (storedToken && storedUser) {
        try {
          const parsed = JSON.parse(storedUser);
          if (parsed && parsed.email) {
            setUser(parsed);
            setToken(storedToken);
          } else {
            logout();
          }
        } catch (e) {
          console.error('Failed to parse cached user', e);
          logout();
        }
      }
      setLoading(false);
    };
    initializeAuth();
  }, []);

  const extractUserData = (data) => {
    if (!data) return null;
    if (data.user) {
      return {
        id: data.user.id || data.id,
        email: data.user.email || data.email,
        fullName: data.user.fullName || data.name || data.fullName,
        role: data.user.role || data.role,
        flatNumber: data.user.flatNumber || data.flatNumber || '',
        buildingName: data.user.buildingName || data.buildingName || ''
      };
    }
    return {
      id: data.id,
      email: data.email,
      fullName: data.name || data.fullName,
      role: data.role,
      flatNumber: data.flatNumber || '',
      buildingName: data.buildingName || ''
    };
  };

  const login = async (email, password) => {
    const res = await api.login(email.trim(), password);
    const receivedToken = res.data?.token;
    const receivedUser = extractUserData(res.data);

    if (!receivedToken) {
      throw new Error('No authentication token returned by server');
    }

    localStorage.setItem('bb_token', receivedToken);
    localStorage.setItem('bb_user', JSON.stringify(receivedUser));
    setToken(receivedToken);
    setUser(receivedUser);
    return receivedUser;
  };

  const register = async (registerData) => {
    const res = await api.register(registerData);
    const receivedToken = res.data?.token;
    const receivedUser = extractUserData(res.data);

    if (receivedToken) {
      localStorage.setItem('bb_token', receivedToken);
      localStorage.setItem('bb_user', JSON.stringify(receivedUser));
      setToken(receivedToken);
      setUser(receivedUser);
    }
    return receivedUser;
  };

  const loginAsDemo = async (demoUser) => {
    return await login(demoUser.email, demoUser.password);
  };

  const logout = () => {
    localStorage.removeItem('bb_token');
    localStorage.removeItem('bb_user');
    try {
      const keysToRemove = [];
      for (let i = 0; i < localStorage.length; i++) {
        const k = localStorage.key(i);
        if (k && (k.startsWith('bb_') || k.startsWith('basket') || k.includes('cart') || k.includes('order'))) {
          keysToRemove.push(k);
        }
      }
      keysToRemove.forEach((k) => localStorage.removeItem(k));
    } catch (e) {
      console.warn('Error clearing localStorage on logout', e);
    }
    setToken(null);
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, token, loading, login, register, loginAsDemo, logout }}>
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
