import React from 'react';
import { useAuth, DEMO_USERS } from '../context/AuthContext';
import { Shield, Home, Store, UserCheck } from 'lucide-react';

export const DemoLoginBar = ({ onUserSwitched }) => {
  const { user, loginAsDemo, logout } = useAuth();

  const handleSelect = async (demoUser) => {
    try {
      await loginAsDemo(demoUser);
      if (onUserSwitched) onUserSwitched();
    } catch (err) {
      console.error('Demo login failed', err);
    }
  };

  const getRoleIcon = (role) => {
    switch (role) {
      case 'ADMIN':
        return <Shield className="w-3.5 h-3.5 text-indigo-500" />;
      case 'VENDOR':
        return <Store className="w-3.5 h-3.5 text-amber-500" />;
      default:
        return <Home className="w-3.5 h-3.5 text-emerald-500" />;
    }
  };

  return (
    <div className="bg-slate-900 text-slate-200 px-4 py-2 border-b border-slate-800 text-xs">
      <div className="max-w-7xl mx-auto flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2 font-medium">
          <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded bg-brand-500/20 text-brand-300 font-bold border border-brand-500/30">
            <UserCheck className="w-3 h-3 text-brand-400" />
            1-Click Demo Login
          </span>
          <span className="text-slate-400 hidden sm:inline">Switch user persona instantly:</span>
        </div>

        <div className="flex flex-wrap items-center gap-1.5">
          {DEMO_USERS.map((demo) => {
            const isActive = user?.email === demo.email;
            return (
              <button
                key={demo.email}
                onClick={() => handleSelect(demo)}
                className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg font-medium transition-all ${
                  isActive
                    ? 'bg-brand-500 text-white font-bold shadow-sm'
                    : 'bg-slate-800/80 hover:bg-slate-700 text-slate-300 border border-slate-700/60'
                }`}
              >
                {getRoleIcon(demo.role)}
                <span>{demo.label}</span>
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
};
