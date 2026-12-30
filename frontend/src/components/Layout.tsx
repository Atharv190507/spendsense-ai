import { useState } from 'react';
import {
  LayoutDashboard,
  Receipt,
  PlusCircle,
  PiggyBank,
  Sparkles,
  MessageSquareText,
  Tags,
  Settings,
  LogOut,
  ShieldCheck,
  Menu,
  X,
  IndianRupee,
} from 'lucide-react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import ShinyText from './reactbits/ShinyText';

const NAV_ITEMS = [
  { to: '/', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/expenses', label: 'Transactions', icon: Receipt },
  { to: '/expenses/new', label: 'Quick Add', icon: PlusCircle },
  { to: '/budgets', label: 'Budgets', icon: PiggyBank },
  { to: '/insights', label: 'Insights', icon: Sparkles },
  { to: '/chat', label: 'Chat', icon: MessageSquareText },
  { to: '/categories', label: 'Categories', icon: Tags },
  { to: '/settings', label: 'Settings', icon: Settings },
];

const MOBILE_BAR = [NAV_ITEMS[0], NAV_ITEMS[1], NAV_ITEMS[2], NAV_ITEMS[3], NAV_ITEMS[5]];

export function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [drawerOpen, setDrawerOpen] = useState(false);

  const handleLogout = async () => {
    setDrawerOpen(false);
    await logout();
    navigate('/auth/login');
  };

  return (
    <div className="min-h-screen flex bg-[#F8FAFC] text-[#0F172A]">
      {/* Desktop Sidebar — subtle cooler neutral layer per Operate guidelines */}
      <aside className="hidden lg:flex lg:flex-col lg:w-64 bg-white border-r border-slate-200 px-3.5 py-5 sticky top-0 h-screen shrink-0">
        <div className="flex items-center gap-2.5 px-2.5 mb-6">
          <div className="w-9 h-9 rounded-xl bg-[#0E7490] flex items-center justify-center text-white shadow-sm">
            <IndianRupee className="w-4.5 h-4.5 stroke-[2.5]" />
          </div>
          <div className="min-w-0">
            <div className="font-bold tracking-tight text-slate-900 leading-none text-[15px]">
              SpendSense AI
            </div>
            <div className="text-[11px] mt-1 font-medium leading-none">
              <ShinyText
                text="Accurate · Explained"
                color="#64748b"
                shineColor="#0e7490"
                speed={4.5}
              />
            </div>
          </div>
        </div>

        <nav className="flex-1 space-y-0.5" aria-label="Primary navigation">
          {NAV_ITEMS.map(({ to, label, icon: Icon, end }) => (
            <NavLink
              key={to}
              to={to}
              end={end}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition-colors duration-150 ${
                  isActive
                    ? 'bg-[#ECFEFF] text-[#0E7490] ring-1 ring-inset ring-cyan-200/80'
                    : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
                }`
              }
            >
              <Icon className="w-4 h-4 shrink-0" />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="mt-4 pt-4 border-t border-slate-200 space-y-3">
          <div className="flex items-center gap-2 px-2.5 py-2 rounded-lg bg-emerald-50 text-emerald-800 border border-emerald-200/60 text-[11px] font-medium">
            <ShieldCheck className="w-3.5 h-3.5 shrink-0" />
            <span>Private · INR (₹) ledger</span>
          </div>
          <div className="flex items-center justify-between gap-2 px-1.5">
            <div className="flex items-center gap-2.5 min-w-0">
              <div className="w-8 h-8 rounded-full bg-slate-100 border border-slate-200 text-slate-700 font-semibold text-xs flex items-center justify-center shrink-0">
                {(user?.name || 'U').slice(0, 1).toUpperCase()}
              </div>
              <div className="min-w-0">
                <div className="text-sm font-semibold text-slate-900 truncate leading-tight">
                  {user?.name}
                </div>
                <div className="text-[11px] text-slate-500 truncate">{user?.email}</div>
              </div>
            </div>
            <button
              type="button"
              onClick={handleLogout}
              title="Sign out"
              aria-label="Sign out"
              className="p-2 rounded-lg text-slate-500 hover:text-red-600 hover:bg-red-50 transition-colors cursor-pointer shrink-0"
            >
              <LogOut className="w-4 h-4" />
            </button>
          </div>
        </div>
      </aside>

      {/* Main Column */}
      <div className="flex-1 flex flex-col min-w-0">
        {/* Tablet / Mobile Header */}
        <header className="lg:hidden sticky top-0 z-20 glass-panel border-b px-4 py-3 flex items-center justify-between">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-[#0E7490] text-white flex items-center justify-center">
              <IndianRupee className="w-4 h-4 stroke-[2.5]" />
            </div>
            <span className="font-bold text-slate-900 text-[15px]">SpendSense AI</span>
          </div>
          <button
            type="button"
            onClick={() => setDrawerOpen(v => !v)}
            aria-label={drawerOpen ? 'Close menu' : 'Open menu'}
            aria-expanded={drawerOpen}
            className="min-w-[38px] min-h-[38px] inline-flex items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-700 hover:bg-slate-50 cursor-pointer"
          >
            {drawerOpen ? <X className="w-4 h-4" /> : <Menu className="w-4 h-4" />}
          </button>
        </header>

        {/* Mobile Full Navigation Drawer (ensures Insights, Categories, Settings & Logout are reachable) */}
        {drawerOpen && (
          <div className="lg:hidden fixed inset-0 z-40 flex">
            <div
              className="fixed inset-0 bg-slate-900/35 backdrop-blur-[2px]"
              onClick={() => setDrawerOpen(false)}
              aria-hidden="true"
            />
            <div className="relative z-50 w-72 max-w-[85vw] bg-white h-full shadow-xl border-r border-slate-200 p-4 flex flex-col">
              <div className="flex items-center justify-between mb-5 px-1">
                <span className="font-bold text-slate-900">Menu</span>
                <button
                  type="button"
                  onClick={() => setDrawerOpen(false)}
                  aria-label="Close menu"
                  className="p-2 rounded-lg text-slate-500 hover:bg-slate-100"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>
              <nav className="flex-1 space-y-1" aria-label="Mobile menu navigation">
                {NAV_ITEMS.map(({ to, label, icon: Icon, end }) => (
                  <NavLink
                    key={to}
                    to={to}
                    end={end}
                    onClick={() => setDrawerOpen(false)}
                    className={({ isActive }) =>
                      `flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium ${
                        isActive
                          ? 'bg-[#ECFEFF] text-[#0E7490]'
                          : 'text-slate-700 hover:bg-slate-100'
                      }`
                    }
                  >
                    <Icon className="w-4 h-4" />
                    {label}
                  </NavLink>
                ))}
              </nav>
              <button
                type="button"
                onClick={handleLogout}
                className="mt-4 w-full btn-secondary text-red-700 border-red-200 hover:bg-red-50"
              >
                <LogOut className="w-4 h-4" />
                Sign out
              </button>
            </div>
          </div>
        )}

        <main className="flex-1 px-4 sm:px-6 lg:px-8 py-6 pb-24 lg:pb-8 max-w-7xl w-full mx-auto animate-enter">
          <Outlet />
        </main>

        {/* Mobile Bottom Navigation */}
        <nav
          aria-label="Mobile quick navigation"
          className="lg:hidden fixed bottom-0 inset-x-0 z-30 glass-panel border-t flex justify-around py-1.5 px-1"
        >
          {MOBILE_BAR.map(({ to, label, icon: Icon, end }) => (
            <NavLink
              key={to}
              to={to}
              end={end}
              className={({ isActive }) =>
                `flex flex-col items-center justify-center gap-0.5 min-w-[56px] min-h-[44px] px-2 py-1 rounded-lg text-[10px] font-medium transition-colors ${
                  isActive ? 'text-[#0E7490] bg-[#ECFEFF]/70' : 'text-slate-500'
                }`
              }
            >
              <Icon className="w-5 h-5" />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>
      </div>
    </div>
  );
}
