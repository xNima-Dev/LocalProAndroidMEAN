import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Eye, EyeOff, Loader2 } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const { login } = useAuth();
  const navigate = useNavigate();

  const handleLogin = async (e) => {
    e.preventDefault();
    if (!email || !password) {
      setError('Please fill in both Email and Password.');
      return;
    }
    setError('');
    setLoading(true);

    try {
      const user = await login(email, password);
      if (user.role === 'provider') {
        navigate('/provider');
      } else {
        navigate('/');
      }
    } catch (err) {
      setError(err.message || 'Invalid Email or Password');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#0F172A] flex flex-col justify-between px-6 py-6 max-w-md mx-auto">
      <form onSubmit={handleLogin} className="flex-1 flex flex-col">
        
        {/* ImageView id="@+id/imgLogo" (120dp x 120dp, marginTop 60dp) */}
        <div className="flex justify-center mt-12 mb-6">
          <img
            src="/localpro_logo.jpg"
            alt="LocalPro Logo"
            className="w-[120px] h-[120px] rounded-2xl object-cover shadow-lg"
          />
        </div>

        {/* TextView id="@+id/tvWelcome" ("Welcome Back!", 30sp, bold, white) */}
        <h1 className="text-[30px] font-bold text-white text-center leading-tight">
          Welcome Back!
        </h1>

        {/* TextView id="@+id/tvSubtitle" ("Login to access LocalPro services", 16sp, #94A3B8, marginTop 8dp) */}
        <p className="text-[16px] text-[#94A3B8] text-center mt-2">
          Login to access LocalPro services
        </p>

        {error && (
          <div className="mt-4 p-3 rounded-lg bg-rose-500/15 border border-rose-500/40 text-rose-400 text-xs text-center font-medium">
            {error}
          </div>
        )}

        {/* TextInputLayout id="@+id/layoutEmail" (marginTop 40dp, Outlined Box, #00D2FF stroke) */}
        <div className="mt-10 relative">
          <label className="block text-xs font-semibold text-[#00D2FF] mb-1.5 uppercase tracking-wider">
            Email Address
          </label>
          <input
            type="email"
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="Enter your email"
            className="w-full bg-transparent border border-slate-700 focus:border-[#00D2FF] rounded-lg px-4 py-3.5 text-white placeholder-slate-500 focus:outline-none focus:ring-1 focus:ring-[#00D2FF] transition-all text-[15px]"
          />
        </div>

        {/* TextInputLayout id="@+id/layoutPassword" (marginTop 16dp, Outlined Box, passwordToggleEnabled) */}
        <div className="mt-4 relative">
          <label className="block text-xs font-semibold text-[#00D2FF] mb-1.5 uppercase tracking-wider">
            Password
          </label>
          <div className="relative">
            <input
              type={showPassword ? 'text' : 'password'}
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Enter your password"
              className="w-full bg-transparent border border-slate-700 focus:border-[#00D2FF] rounded-lg pl-4 pr-12 py-3.5 text-white placeholder-slate-500 focus:outline-none focus:ring-1 focus:ring-[#00D2FF] transition-all text-[15px]"
            />
            <button
              type="button"
              onClick={() => setShowPassword(!showPassword)}
              className="absolute right-3.5 top-1/2 -translate-y-1/2 text-[#94A3B8] hover:text-[#00D2FF] transition-colors p-1"
            >
              {showPassword ? <EyeOff className="w-5 h-5" /> : <Eye className="w-5 h-5" />}
            </button>
          </div>
        </div>

        {/* MaterialButton id="@+id/btnLogin" (marginTop 32dp, height 56dp, cornerRadius 12dp, bg #00D2FF, text #0F172A, bold, 16sp) */}
        <button
          type="submit"
          disabled={loading}
          className="w-full h-[56px] mt-8 bg-[#00D2FF] hover:bg-[#00bfe8] text-[#0F172A] font-bold text-[16px] rounded-[12px] shadow-lg shadow-[#00D2FF]/20 flex items-center justify-center transition-all disabled:opacity-50"
        >
          {loading ? (
            <div className="flex items-center gap-2">
              <Loader2 className="w-5 h-5 animate-spin" />
              <span>LOGGING IN...</span>
            </div>
          ) : (
            'LOGIN'
          )}
        </button>

        {/* TextView id="@+id/tvRegisterLink" (marginTop 24dp, text "Don't have an account? Sign Up", #00D2FF, 14sp) */}
        <div className="mt-6 mb-8 text-center">
          <Link
            to="/register"
            className="text-[14px] text-[#00D2FF] hover:underline font-semibold"
          >
            Don't have an account? Sign Up
          </Link>
        </div>

      </form>
    </div>
  );
}
