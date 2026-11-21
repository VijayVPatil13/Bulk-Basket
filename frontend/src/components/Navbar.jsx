import React from 'react';
import { useAuth } from '../context/AuthContext';
import { ShoppingBag, LogOut, User as UserIcon, Shield, Store, Home } from 'lucide-react';

export const Navbar = ({ onOpenBasket, basketCount }) => {
  const { user, logout } = useAuth();

  const getRoleBadge = (role) => {
    switch (role) {
      case 'ADMIN':
        return (
          <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-bold bg-indigo-50 text-indigo-700 border border-indigo-200">
            <Shield className="w-3 h-3" /> Admin
          </span>
        );
      case 'VENDOR':
        return (
          <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-bold bg-amber-50 text-amber-700 border border-amber-200">
            <Store className="w-3 h-3" /> Vendor
          </span>
        );
      default:
        return (
          <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-bold bg-emerald-50 text-emerald-700 border border-emerald-200">
            <Home className="w-3 h-3" /> Resident
          </span>
        );
    }
  };

  return (
    <header className="bg-white border-b border-slate-200 sticky top-0 z-30 shadow-xs">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
        {/* Brand */}
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-gradient-to-tr from-brand-600 to-brand-400 flex items-center justify-center text-white shadow-md shadow-brand-500/20">
            <ShoppingBag className="w-5 h-5" />
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h1 className="text-xl font-extrabold tracking-tight text-slate-900">Bulk Basket</h1>
              <span className="text-[10px] uppercase font-bold tracking-wider px-1.5 py-0.5 bg-slate-100 text-slate-600 rounded">
                v1.0
              </span>
            </div>
            <p className="text-xs text-slate-500 hidden sm:block">Residential Group-Buying &amp; Automated Negotiation</p>
          </div>
        </div>

        {/* Right Action / Profile */}
        <div className="flex items-center gap-3">
          {user ? (
            <>
              {user.role === 'RESIDENT' && onOpenBasket && (
                <button
                  onClick={onOpenBasket}
                  className="relative p-2 rounded-xl bg-slate-100 hover:bg-slate-200 text-slate-700 transition"
                  title="View My Basket"
                >
                  <ShoppingBag className="w-5 h-5 text-brand-700" />
                  {basketCount > 0 && (
                    <span className="absolute -top-1 -right-1 bg-brand-600 text-white text-[11px] font-bold w-5 h-5 rounded-full flex items-center justify-center shadow-sm">
                      {basketCount}
                    </span>
                  )}
                </button>
              )}

              <div className="flex items-center gap-2.5 pl-2 border-l border-slate-200">
                <div className="w-8 h-8 rounded-full bg-slate-100 flex items-center justify-center text-slate-600 font-bold text-xs border border-slate-200">
                  {user.fullName ? user.fullName.charAt(0).toUpperCase() : <UserIcon className="w-4 h-4" />}
                </div>
                <div className="hidden sm:block text-left">
                  <div className="flex items-center gap-1.5">
                    <p className="text-sm font-bold text-slate-900 leading-tight">{user.fullName}</p>
                    {getRoleBadge(user.role)}
                  </div>
                  <p className="text-xs text-slate-400">
                    {user.flatNumber ? `Flat ${user.flatNumber} • ${user.buildingName || 'Community'}` : user.email}
                  </p>
                </div>
              </div>

              <button
                onClick={logout}
                className="p-2 rounded-xl hover:bg-rose-50 text-slate-400 hover:text-rose-600 transition"
                title="Log Out"
              >
                <LogOut className="w-4 h-4" />
              </button>
            </>
          ) : (
            <span className="text-xs font-semibold text-slate-400 hidden sm:inline">
              Sign In to Your Community Portal
            </span>
          )}
        </div>
      </div>
    </header>
  );
};
