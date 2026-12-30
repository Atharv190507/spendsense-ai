import { useState, type FormEvent } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { ArrowRight, ShieldCheck, Sparkles, Calculator, IndianRupee } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { ApiError } from '../api/client';
import BlurText from '../components/reactbits/BlurText';
import ShinyText from '../components/reactbits/ShinyText';

export function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const returnTo = searchParams.get('returnTo') || '/';

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      await login(email, password);
      navigate(returnTo, { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Unable to sign in. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen grid lg:grid-cols-2">
      {/* Left Brand Showcase */}
      <div className="hidden lg:flex flex-col justify-between p-12 text-white auth-mesh relative overflow-hidden">
        <div className="flex items-center gap-3 relative z-10">
          <div className="w-10 h-10 rounded-xl bg-[#0E7490] flex items-center justify-center shadow-lg">
            <IndianRupee className="w-5 h-5 stroke-[2.5]" />
          </div>
          <span className="font-bold text-xl tracking-tight">SpendSense AI</span>
        </div>

        <div className="space-y-6 max-w-lg relative z-10">
          <div className="inline-flex items-center gap-2 px-3 py-1.5 rounded-full bg-white/10 border border-white/15 text-xs font-medium backdrop-blur-sm">
            <Sparkles className="w-3.5 h-3.5 text-cyan-300" />
            <ShinyText
              text="Grounded Personal Finance · INR"
              color="#cbd5e1"
              shineColor="#ffffff"
              speed={4}
            />
          </div>

          <h1 className="text-[2.5rem] font-extrabold leading-[1.12] tracking-[-0.03em]">
            <BlurText
              text="Java computes every rupee. AI only explains it."
              delay={55}
              animateBy="words"
              direction="bottom"
            />
          </h1>

          <p className="text-slate-300 text-[15px] leading-relaxed max-w-[54ch]">
            Log expenses in plain English, track monthly INR budgets with smart 80%/100% alerts, and
            ask questions backed directly by your computed figures — never guesses.
          </p>

          <div className="grid grid-cols-2 gap-4 pt-2">
            <div className="p-4 rounded-2xl bg-white/[0.06] border border-white/10">
              <Calculator className="w-5 h-5 text-cyan-300 mb-2" />
              <div className="font-semibold text-sm">Verified Math</div>
              <div className="text-xs text-slate-300 mt-0.5">Exact SQL & BigDecimal totals</div>
            </div>
            <div className="p-4 rounded-2xl bg-white/[0.06] border border-white/10">
              <ShieldCheck className="w-5 h-5 text-emerald-300 mb-2" />
              <div className="font-semibold text-sm">Private by Design</div>
              <div className="text-xs text-slate-300 mt-0.5">In-memory JWT & rotating cookies</div>
            </div>
          </div>
        </div>

        <p className="text-xs text-slate-400 relative z-10">
          Monthly insights read aggregate totals only — private notes stay inside your ledger.
        </p>
      </div>

      {/* Right Sign-In Form */}
      <div className="flex items-center justify-center p-6 sm:p-10 bg-[#F8FAFC]">
        <div className="w-full max-w-md card-surface p-8 space-y-6">
          <div>
            <div className="lg:hidden flex items-center gap-2.5 mb-5">
              <div className="w-8 h-8 rounded-lg bg-[#0E7490] text-white flex items-center justify-center">
                <IndianRupee className="w-4 h-4 stroke-[2.5]" />
              </div>
              <span className="font-bold text-slate-900">SpendSense AI</span>
            </div>
            <h2 className="text-2xl font-bold tracking-tight text-slate-900">Welcome back</h2>
            <p className="text-sm text-slate-600 mt-1">Sign in to your private expense tracker</p>
          </div>

          {error && (
            <div
              role="alert"
              className="text-sm text-red-800 bg-red-50 border border-red-200 rounded-xl px-4 py-3"
            >
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label htmlFor="email" className="block text-sm font-medium text-slate-700 mb-1.5">
                Email
              </label>
              <input
                id="email"
                type="email"
                required
                autoComplete="email"
                value={email}
                onChange={e => setEmail(e.target.value)}
                placeholder="kiran@example.com"
                className="field-input"
              />
            </div>

            <div>
              <label htmlFor="password" className="block text-sm font-medium text-slate-700 mb-1.5">
                Password
              </label>
              <input
                id="password"
                type="password"
                required
                autoComplete="current-password"
                value={password}
                onChange={e => setPassword(e.target.value)}
                placeholder="Enter your password"
                className="field-input"
              />
            </div>

            <button type="submit" disabled={submitting} className="btn-primary w-full">
              {submitting ? 'Signing in…' : 'Sign in'}
              <ArrowRight className="w-4 h-4" />
            </button>
          </form>

          <p className="text-center text-sm text-slate-600">
            New to SpendSense AI?{' '}
            <Link to="/auth/register" className="font-semibold text-[#0E7490] hover:underline">
              Create an account
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}
