import React, { useState, useEffect } from 'react';
import { useAuth, DEMO_USERS } from './context/AuthContext';
import { api } from './api/client';
import { Navbar } from './components/Navbar';
import { LifecycleStepper } from './components/LifecycleStepper';
import { AdminDashboard } from './components/AdminDashboard';
import { ResidentDashboard } from './components/ResidentDashboard';
import { VendorDashboard } from './components/VendorDashboard';
import { formatStatusLabel } from './utils/formatters';
import {
  ShoppingBag,
  RefreshCw,
  Sparkles,
  Shield,
  Home,
  Store,
  Layers,
  Lock,
  Mail,
  User,
  Building,
  KeyRound,
  AlertCircle,
  ArrowRight,
  CheckCircle2,
  LogIn,
  UserPlus
} from 'lucide-react';

export default function App() {
  const { user, login, register, logout } = useAuth();
  const [windows, setWindows] = useState([]);
  const [selectedWindowId, setSelectedWindowId] = useState(null);
  const [basketCount, setBasketCount] = useState(0);
  const [isRefreshing, setIsRefreshing] = useState(false);

  // Auth Tabs State: 'signin' | 'register'
  const [authTab, setAuthTab] = useState('signin');

  // Sign In Form State
  const [loginEmail, setLoginEmail] = useState('');
  const [loginPassword, setLoginPassword] = useState('');
  const [loginError, setLoginError] = useState('');
  const [loggingIn, setLoggingIn] = useState(false);
  const [activeDemoRole, setActiveDemoRole] = useState(null);
  const [loginFormKey, setLoginFormKey] = useState(0);

  const resetLoginForm = () => {
    setLoginEmail('');
    setLoginPassword('');
    setLoginError('');
    setActiveDemoRole(null);
    setLoginFormKey((k) => k + 1);
  };

  // Register Form State
  const [regFullName, setRegFullName] = useState('');
  const [regEmail, setRegEmail] = useState('');
  const [regPassword, setRegPassword] = useState('');
  const [regRole, setRegRole] = useState('RESIDENT');
  const [regFlatNumber, setRegFlatNumber] = useState('');
  const [regBuildingName, setRegBuildingName] = useState('Palm Heights Community');
  const [regError, setRegError] = useState('');
  const [registering, setRegistering] = useState(false);

  const resetRegisterForm = () => {
    setRegFullName('');
    setRegEmail('');
    setRegPassword('');
    setRegRole('RESIDENT');
    setRegFlatNumber('');
    setRegBuildingName('Palm Heights Community');
    setRegError('');
  };

  // Reset input fields whenever switching between auth tabs
  useEffect(() => {
    if (authTab === 'signin') {
      resetLoginForm();
    } else if (authTab === 'register') {
      resetRegisterForm();
    }
  }, [authTab]);

  // Reset all auth forms, basket count, and window selections on logout
  useEffect(() => {
    if (!user) {
      resetLoginForm();
      resetRegisterForm();
      setAuthTab('signin');
      setBasketCount(0);
      setWindows([]);
      setSelectedWindowId(null);
    }
  }, [user]);

  const fetchWindows = async () => {
    try {
      setIsRefreshing(true);
      const res = await api.getWindows();
      setWindows(res.data || []);
      if (res.data && res.data.length > 0) {
        if (!selectedWindowId || !res.data.some(w => w.id === selectedWindowId)) {
          setSelectedWindowId(res.data[0].id);
        }
      }
    } catch (err) {
      console.error('Failed to fetch windows', err);
    } finally {
      setIsRefreshing(false);
    }
  };

  const fetchBasketCount = async () => {
    if (user?.role === 'RESIDENT' && selectedWindowId) {
      try {
        const res = await api.getMyBasket(selectedWindowId);
        setBasketCount(res.data?.items?.length || 0);
      } catch (e) {
        setBasketCount(0);
      }
    }
  };

  useEffect(() => {
    if (user) {
      fetchWindows();
    }
  }, [user]);

  useEffect(() => {
    if (user) {
      fetchBasketCount();
    }
  }, [selectedWindowId, user]);

  const selectedWindow = windows.find((w) => w.id === selectedWindowId) || windows[0] || null;

  const parseErrorMessage = (err) => {
    if (err.response?.data?.error) {
      return err.response.data.error;
    }
    if (err.response?.data?.message) {
      return err.response.data.message;
    }
    if (err.message && err.message.toLowerCase().includes('network')) {
      return 'Network/CORS error: Cannot reach API Gateway at http://localhost:8080. Ensure the services and Docker containers are running.';
    }
    return err.message || 'Authentication failed. Please verify your credentials.';
  };

  // Submit standard Sign In
  const handleManualLogin = async (e) => {
    e.preventDefault();
    setLoggingIn(true);
    setLoginError('');
    setActiveDemoRole(null);
    try {
      await login(loginEmail, loginPassword);
    } catch (err) {
      setLoginError(parseErrorMessage(err));
    } finally {
      setLoggingIn(false);
    }
  };

  // Execute Quick-Login demo buttons
  const handleDemoQuickLogin = async (demo) => {
    setLoginEmail(demo.email);
    setLoginPassword(demo.password);
    setActiveDemoRole(demo.role);
    setLoggingIn(true);
    setLoginError('');
    try {
      await login(demo.email, demo.password);
    } catch (err) {
      setLoginError(parseErrorMessage(err));
    } finally {
      setLoggingIn(false);
    }
  };

  // Submit Register
  const handleRegister = async (e) => {
    e.preventDefault();
    setRegistering(true);
    setRegError('');
    try {
      await register({
        fullName: regFullName,
        email: regEmail,
        password: regPassword,
        role: regRole,
        flatNumber: regRole === 'RESIDENT' ? regFlatNumber : '',
        buildingName: regBuildingName
      });
    } catch (err) {
      setRegError(parseErrorMessage(err));
    } finally {
      setRegistering(false);
    }
  };

  const getRoleIcon = (role) => {
    switch (role) {
      case 'ADMIN':
        return <Shield className="w-3.5 h-3.5 text-indigo-600" />;
      case 'VENDOR':
        return <Store className="w-3.5 h-3.5 text-amber-600" />;
      default:
        return <Home className="w-3.5 h-3.5 text-emerald-600" />;
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col font-['Plus_Jakarta_Sans',sans-serif]">
      {/* Main Navbar (Only user badge + Logout shown when authenticated; no top demo bar) */}
      <Navbar basketCount={basketCount} />

      {/* Main Content Area */}
      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-8">
        {!user ? (
          /* ========================================================================
             1. UNAUTHENTICATED: Clean Tabbed Sign In / Create Account Landing Page
             ======================================================================== */
          <div className="max-w-xl mx-auto py-4">
            {/* Brand Intro */}
            <div className="text-center mb-8">
              <div className="w-16 h-16 rounded-2xl bg-gradient-to-tr from-brand-600 to-emerald-400 flex items-center justify-center text-white mx-auto shadow-xl shadow-brand-500/20 mb-4">
                <ShoppingBag className="w-8 h-8" />
              </div>
              <h2 className="text-3xl font-black text-slate-900 tracking-tight">Bulk Basket</h2>
              <p className="text-sm text-slate-500 mt-1 max-w-md mx-auto">
                Residential Community Group-Buying &amp; Automated Wholesale Price-Negotiation Platform
              </p>
            </div>

            {/* Auth Card Container */}
            <div className="bg-white rounded-3xl border border-slate-200/80 shadow-xl shadow-slate-200/40 overflow-hidden">
              {/* Tab Selector: Sign In vs Create Account */}
              <div className="flex border-b border-slate-200 bg-slate-50/70 p-1.5 gap-1.5">
                <button
                  type="button"
                  onClick={() => {
                    setAuthTab('signin');
                    resetLoginForm();
                  }}
                  className={`flex-1 py-2.5 rounded-2xl font-bold text-xs flex items-center justify-center gap-2 transition ${authTab === 'signin'
                      ? 'bg-white text-slate-900 shadow-xs border border-slate-200/60'
                      : 'text-slate-500 hover:text-slate-800 hover:bg-slate-100/60'
                    }`}
                >
                  <LogIn className="w-4 h-4 text-brand-600" />
                  <span>Sign In</span>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setAuthTab('register');
                    resetRegisterForm();
                  }}
                  className={`flex-1 py-2.5 rounded-2xl font-bold text-xs flex items-center justify-center gap-2 transition ${authTab === 'register'
                      ? 'bg-white text-slate-900 shadow-xs border border-slate-200/60'
                      : 'text-slate-500 hover:text-slate-800 hover:bg-slate-100/60'
                    }`}
                >
                  <UserPlus className="w-4 h-4 text-brand-600" />
                  <span>Create Account</span>
                </button>
              </div>

              <div className="p-7">
                {/* ----------------------------------------------------
                    TAB 1: SIGN IN FORM
                    ---------------------------------------------------- */}
                {authTab === 'signin' && (
                  <div>
                    <div className="mb-5">
                      <h3 className="text-base font-extrabold text-slate-900">Sign in to your account</h3>
                      <p className="text-xs text-slate-400 mt-0.5">
                        Enter your credentials or choose a pre-seeded community demo persona.
                      </p>
                    </div>

                    {loginError && (
                      <div className="mb-4 p-3.5 bg-rose-50 border border-rose-200 text-rose-800 rounded-xl text-xs font-semibold flex items-start gap-2.5">
                        <AlertCircle className="w-4 h-4 text-rose-600 shrink-0 mt-0.5" />
                        <span className="flex-1">{loginError}</span>
                      </div>
                    )}

                    <form
                      key={`signin-form-${authTab}-${loginFormKey}`}
                      onSubmit={handleManualLogin}
                      autoComplete="off"
                      className="space-y-4"
                    >
                      <div>
                        <label className="block text-xs font-bold text-slate-700 mb-1">Email Address</label>
                        <div className="relative">
                          <Mail className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
                          <input
                            type="email"
                            required
                            autoComplete="off"
                            name="bb_signin_email"
                            value={loginEmail}
                            onChange={(e) => setLoginEmail(e.target.value)}
                            placeholder="admin@bulkbasket.com"
                            className="w-full pl-10 pr-3.5 py-2.5 rounded-xl border border-slate-200 text-xs text-slate-900 font-medium focus:ring-2 focus:ring-brand-500/30 focus:border-brand-500 outline-none transition"
                          />
                        </div>
                      </div>

                      <div>
                        <label className="block text-xs font-bold text-slate-700 mb-1">Password</label>
                        <div className="relative">
                          <Lock className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
                          <input
                            type="password"
                            required
                            autoComplete="new-password"
                            name="bb_signin_password"
                            value={loginPassword}
                            onChange={(e) => setLoginPassword(e.target.value)}
                            placeholder="••••••••"
                            className="w-full pl-10 pr-3.5 py-2.5 rounded-xl border border-slate-200 text-xs text-slate-900 font-medium focus:ring-2 focus:ring-brand-500/30 focus:border-brand-500 outline-none transition"
                          />
                        </div>
                      </div>

                      <button
                        type="submit"
                        disabled={loggingIn}
                        className="w-full py-2.5 rounded-xl bg-slate-900 hover:bg-slate-800 text-white font-extrabold text-xs shadow-md transition disabled:opacity-50 flex items-center justify-center gap-2"
                      >
                        {loggingIn && !activeDemoRole ? (
                          <RefreshCw className="w-4 h-4 animate-spin" />
                        ) : (
                          <LogIn className="w-4 h-4" />
                        )}
                        <span>{loggingIn && !activeDemoRole ? 'Signing in...' : 'Sign In'}</span>
                      </button>
                    </form>

                    {/* Quick-Fill Demo Personas Divider */}
                    <div className="relative my-6 text-center">
                      <div className="absolute inset-0 flex items-center">
                        <div className="w-full border-t border-slate-200"></div>
                      </div>
                      <span className="relative px-3 bg-white text-[11px] font-bold uppercase tracking-wider text-slate-400">
                        Or Quick-Fill Seeded Demo Personas
                      </span>
                    </div>

                    {/* Seeded Demo Login Grid (Compact Buttons) */}
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                      {DEMO_USERS.map((demo) => {
                        const isThisLoggingIn = loggingIn && activeDemoRole === demo.role;
                        return (
                          <button
                            key={demo.email}
                            type="button"
                            disabled={loggingIn}
                            onClick={() => handleDemoQuickLogin(demo)}
                            className="p-2.5 rounded-xl border border-slate-200 hover:border-brand-500 hover:bg-brand-50/50 transition text-left flex items-center justify-between group disabled:opacity-50 bg-slate-50/50"
                          >
                            <div className="flex items-center gap-2 min-w-0">
                              <div className="w-7 h-7 rounded-lg bg-white border border-slate-200 flex items-center justify-center shrink-0">
                                {getRoleIcon(demo.role)}
                              </div>
                              <div className="truncate">
                                <p className="text-xs font-bold text-slate-900 truncate leading-snug">
                                  {demo.label}
                                </p>
                                <p className="text-[10px] text-slate-400 truncate">
                                  {demo.email}
                                </p>
                              </div>
                            </div>

                            {isThisLoggingIn ? (
                              <RefreshCw className="w-3.5 h-3.5 animate-spin text-brand-600 shrink-0" />
                            ) : (
                              <ArrowRight className="w-3.5 h-3.5 text-slate-300 group-hover:text-brand-600 transition shrink-0" />
                            )}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}

                {/* ----------------------------------------------------
                    TAB 2: REGISTER FORM
                    ---------------------------------------------------- */}
                {authTab === 'register' && (
                  <div>
                    <div className="mb-5">
                      <h3 className="text-base font-extrabold text-slate-900">Create a New Account</h3>
                      <p className="text-xs text-slate-400 mt-0.5">
                        Register as a Resident, Building Admin, or Wholesale Vendor.
                      </p>
                    </div>

                    {regError && (
                      <div className="mb-4 p-3.5 bg-rose-50 border border-rose-200 text-rose-800 rounded-xl text-xs font-semibold flex items-start gap-2.5">
                        <AlertCircle className="w-4 h-4 text-rose-600 shrink-0 mt-0.5" />
                        <span className="flex-1">{regError}</span>
                      </div>
                    )}

                    <form onSubmit={handleRegister} autoComplete="off" className="space-y-3.5">
                      <div>
                        <label className="block text-xs font-bold text-slate-700 mb-1">Full Name</label>
                        <div className="relative">
                          <User className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
                          <input
                            type="text"
                            required
                            autoComplete="off"
                            value={regFullName}
                            onChange={(e) => setRegFullName(e.target.value)}
                            placeholder="e.g. Maya Deshmukh"
                            className="w-full pl-10 pr-3.5 py-2.5 rounded-xl border border-slate-200 text-xs text-slate-900 font-medium focus:ring-2 focus:ring-brand-500/30 focus:border-brand-500 outline-none transition"
                          />
                        </div>
                      </div>

                      <div>
                        <label className="block text-xs font-bold text-slate-700 mb-1">Email Address</label>
                        <div className="relative">
                          <Mail className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
                          <input
                            type="email"
                            required
                            autoComplete="off"
                            value={regEmail}
                            onChange={(e) => setRegEmail(e.target.value)}
                            placeholder="maya@bulkbasket.com"
                            className="w-full pl-10 pr-3.5 py-2.5 rounded-xl border border-slate-200 text-xs text-slate-900 font-medium focus:ring-2 focus:ring-brand-500/30 focus:border-brand-500 outline-none transition"
                          />
                        </div>
                      </div>

                      <div>
                        <label className="block text-xs font-bold text-slate-700 mb-1">Password</label>
                        <div className="relative">
                          <Lock className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
                          <input
                            type="password"
                            required
                            autoComplete="new-password"
                            value={regPassword}
                            onChange={(e) => setRegPassword(e.target.value)}
                            placeholder="At least 6 characters"
                            className="w-full pl-10 pr-3.5 py-2.5 rounded-xl border border-slate-200 text-xs text-slate-900 font-medium focus:ring-2 focus:ring-brand-500/30 focus:border-brand-500 outline-none transition"
                          />
                        </div>
                      </div>

                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                        <div>
                          <label className="block text-xs font-bold text-slate-700 mb-1">Account Role</label>
                          <select
                            value={regRole}
                            autoComplete="off"
                            onChange={(e) => setRegRole(e.target.value)}
                            className="w-full px-3 py-2.5 rounded-xl border border-slate-200 text-xs text-slate-900 font-semibold focus:ring-2 focus:ring-brand-500/30 focus:border-brand-500 outline-none bg-white transition"
                          >
                            <option value="RESIDENT">RESIDENT (Community Buyer)</option>
                            <option value="ADMIN">ADMIN (Building Admin)</option>
                            <option value="VENDOR">VENDOR (Wholesale Supplier)</option>
                          </select>
                        </div>

                        {regRole === 'RESIDENT' ? (
                          <div>
                            <label className="block text-xs font-bold text-slate-700 mb-1">Flat / Unit Number</label>
                            <div className="relative">
                              <Home className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
                              <input
                                type="text"
                                required
                                autoComplete="off"
                                value={regFlatNumber}
                                onChange={(e) => setRegFlatNumber(e.target.value)}
                                placeholder="e.g. C-302"
                                className="w-full pl-10 pr-3.5 py-2.5 rounded-xl border border-slate-200 text-xs text-slate-900 font-medium focus:ring-2 focus:ring-brand-500/30 focus:border-brand-500 outline-none transition"
                              />
                            </div>
                          </div>
                        ) : (
                          <div>
                            <label className="block text-xs font-bold text-slate-700 mb-1">Community / Hub</label>
                            <div className="relative">
                              <Building className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
                              <input
                                type="text"
                                autoComplete="off"
                                value={regBuildingName}
                                onChange={(e) => setRegBuildingName(e.target.value)}
                                placeholder="Palm Heights Community"
                                className="w-full pl-10 pr-3.5 py-2.5 rounded-xl border border-slate-200 text-xs text-slate-900 font-medium focus:ring-2 focus:ring-brand-500/30 focus:border-brand-500 outline-none transition"
                              />
                            </div>
                          </div>
                        )}
                      </div>

                      <button
                        type="submit"
                        disabled={registering}
                        className="w-full py-2.5 mt-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-extrabold text-xs shadow-md shadow-brand-600/20 transition disabled:opacity-50 flex items-center justify-center gap-2"
                      >
                        {registering ? (
                          <RefreshCw className="w-4 h-4 animate-spin" />
                        ) : (
                          <CheckCircle2 className="w-4 h-4" />
                        )}
                        <span>{registering ? 'Creating Account...' : 'Create Account & Sign In'}</span>
                      </button>
                    </form>
                  </div>
                )}
              </div>
            </div>
          </div>
        ) : (
          /* ========================================================================
             2. AUTHENTICATED: Role-Adaptive Dashboards & State Machine
             ======================================================================== */
          <div className="space-y-6">
            {/* Window Selector & Live Lifecycle Stepper */}
            <div className="space-y-4">
              {windows.length > 1 && (
                <div className="flex items-center justify-between bg-white p-3.5 rounded-2xl border border-slate-200/80 shadow-2xs">
                  <div className="flex items-center gap-2">
                    <Layers className="w-4 h-4 text-slate-500" />
                    <span className="text-xs font-bold text-slate-700">Ordering Window:</span>
                    <select
                      value={selectedWindowId || ''}
                      onChange={(e) => setSelectedWindowId(Number(e.target.value))}
                      className="text-xs font-bold text-slate-900 bg-slate-50 border border-slate-200 rounded-lg px-2.5 py-1 focus:outline-none"
                    >
                      {windows.map((w) => (
                        <option key={w.id} value={w.id}>
                          #{w.id} - {w.title} ({formatStatusLabel(w.status)})
                        </option>
                      ))}
                    </select>
                  </div>

                  <button
                    onClick={fetchWindows}
                    className="p-1.5 rounded-lg text-slate-500 hover:bg-slate-100 transition"
                    title="Refresh Data"
                  >
                    <RefreshCw className={`w-4 h-4 ${isRefreshing ? 'animate-spin' : ''}`} />
                  </button>
                </div>
              )}

              {/* Lifecycle State Stepper */}
              <LifecycleStepper currentStatus={selectedWindow?.status || 'WINDOW_OPEN'} />
            </div>

            {/* Role Adaptive Dashboards */}
            {user.role === 'ADMIN' && (
              <AdminDashboard
                selectedWindow={selectedWindow}
                onWindowRefresh={fetchWindows}
              />
            )}

            {user.role === 'RESIDENT' && (
              <ResidentDashboard
                key={`resident-${user.id}`}
                selectedWindow={selectedWindow}
                onWindowRefresh={fetchWindows}
                onBasketChange={fetchBasketCount}
              />
            )}

            {user.role === 'VENDOR' && (
              <VendorDashboard
                selectedWindow={selectedWindow}
                onWindowRefresh={fetchWindows}
              />
            )}
          </div>
        )}
      </main>

      {/* Footer */}
      <footer className="mt-auto border-t border-slate-200 bg-white py-4 text-center text-xs text-slate-400">
        <div className="max-w-7xl mx-auto px-4 flex flex-col sm:flex-row items-center justify-between gap-2">
          <span>Bulk Basket © 2026 • Java 21 + Spring Boot + Spring Cloud Microservices</span>
          <div className="flex items-center gap-4 text-[11px] font-semibold text-slate-500">
            <span>Gateway :8080</span>
            <span>Discovery :8761</span>
            <span>Identity :8081</span>
            <span>Order :8082</span>
            <span>Negotiation :8083</span>
            <span>Fulfillment :8084</span>
          </div>
        </div>
      </footer>
    </div>
  );
}
