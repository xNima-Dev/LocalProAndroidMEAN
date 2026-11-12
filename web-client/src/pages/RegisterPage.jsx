import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Eye, EyeOff, Loader2 } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function RegisterPage() {
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState('customer'); // 'customer' or 'provider'
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const { register } = useAuth();
  const navigate = useNavigate();

  const handleRegister = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      const user = await register({
        name,
        email,
        phone,
        password,
        role,
      });

      if (user.role === 'provider') {
        navigate('/provider');
      } else {
        navigate('/');
      }
    } catch (err) {
      setError(err.message || 'Registration failed. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#0F172A] px-6 py-6 max-w-md mx-auto">
      <form onSubmit={handleRegister} className="flex flex-col">
        
        {/* ImageView id="@+id/imgLogoRegister" (100dp x 100dp, marginTop 20dp, center) */}
        <div className="flex justify-center mt-5">
          <img
            src="/localpro_logo.jpg"
            alt="LocalPro Logo"
            className="w-[100px] h-[100px] rounded-2xl object-cover shadow-lg"
          />
        </div>

        {/* TextView id="@+id/tvRegisterTitle" ("Create Account", 30sp, bold, white, marginTop 24dp) */}
        <h1 className="text-[30px] font-bold text-white text-center mt-6 leading-tight">
          Create Account
        </h1>

        {/* TextView id="@+id/tvRegisterSubtitle" ("Sign up to start with LocalPro services", 16sp, #94A3B8, marginTop 8dp) */}
        <p className="text-[16px] text-[#94A3B8] text-center mt-2">
          Sign up to start with LocalPro services
        </p>

        {error && (
          <div className="mt-4 p-3 rounded-lg bg-rose-500/15 border border-rose-500/40 text-rose-400 text-xs text-center font-medium">
            {error}
          </div>
        )}

        {/* Full Name TextInputLayout (marginTop 32dp) */}
        <div className="mt-8 relative">
          <label className="block text-xs font-semibold text-[#00D2FF] mb-1.5 uppercase tracking-wider">
            Full Name
          </label>
          <input
            type="text"
            required
            id="etRegisterName"
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder="Enter your full name"
            className="w-full bg-transparent border border-slate-700 focus:border-[#00D2FF] rounded-lg px-4 py-3.5 text-white placeholder-slate-500 focus:outline-none focus:ring-1 focus:ring-[#00D2FF] transition-all text-[15px]"
          />
        </div>

        {/* Email Address TextInputLayout (marginTop 16dp) */}
        <div className="mt-4 relative">
          <label className="block text-xs font-semibold text-[#00D2FF] mb-1.5 uppercase tracking-wider">
            Email Address
          </label>
          <input
            type="email"
            required
            id="etRegisterEmail"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="Enter your email"
            className="w-full bg-transparent border border-slate-700 focus:border-[#00D2FF] rounded-lg px-4 py-3.5 text-white placeholder-slate-500 focus:outline-none focus:ring-1 focus:ring-[#00D2FF] transition-all text-[15px]"
          />
        </div>

        {/* Phone Number TextInputLayout (marginTop 16dp) */}
        <div className="mt-4 relative">
          <label className="block text-xs font-semibold text-[#00D2FF] mb-1.5 uppercase tracking-wider">
            Phone Number
          </label>
          <input
            type="tel"
            required
            id="etRegisterPhone"
            value={phone}
            onChange={(e) => setPhone(e.target.value)}
            placeholder="077 123 4567"
            className="w-full bg-transparent border border-slate-700 focus:border-[#00D2FF] rounded-lg px-4 py-3.5 text-white placeholder-slate-500 focus:outline-none focus:ring-1 focus:ring-[#00D2FF] transition-all text-[15px]"
          />
        </div>

        {/* Password TextInputLayout (marginTop 16dp, passwordToggleEnabled) */}
        <div className="mt-4 relative">
          <label className="block text-xs font-semibold text-[#00D2FF] mb-1.5 uppercase tracking-wider">
            Password
          </label>
          <div className="relative">
            <input
              type={showPassword ? 'text' : 'password'}
              required
              id="etRegisterPassword"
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

        {/* TextView "Select Your Account Type:" (14sp, #94A3B8, marginTop 20dp) */}
        <label className="block text-[14px] text-[#94A3B8] mt-5 mb-2 font-medium">
          Select Your Account Type:
        </label>

        {/* FrameLayout spinner_background with Spinner id="@+id/spinnerRole" (height 56dp) */}
        <div className="h-[56dp] bg-[#1E293B] border border-slate-700 rounded-lg p-1 flex items-center">
          <select
            id="spinnerRole"
            value={role}
            onChange={(e) => setRole(e.target.value)}
            className="w-full h-full bg-transparent text-white px-3 text-[15px] focus:outline-none font-semibold cursor-pointer"
          >
            <option value="customer" className="bg-[#1E293B] text-white">
              Customer
            </option>
            <option value="provider" className="bg-[#1E293B] text-white">
              Service Provider
            </option>
          </select>
        </div>

        {/* MaterialButton id="@+id/btnRegister" (marginTop 32dp, height 56dp, cornerRadius 12dp, bg #00D2FF, text #0F172A, bold, 16sp) */}
        <button
          type="submit"
          disabled={loading}
          className="w-full h-[56px] mt-8 bg-[#00D2FF] hover:bg-[#00bfe8] text-[#0F172A] font-bold text-[16px] rounded-[12px] shadow-lg shadow-[#00D2FF]/20 flex items-center justify-center transition-all disabled:opacity-50"
        >
          {loading ? (
            <div className="flex items-center gap-2">
              <Loader2 className="w-5 h-5 animate-spin" />
              <span>CREATING ACCOUNT...</span>
            </div>
          ) : (
            'REGISTER'
          )}
        </button>

        {/* TextView id="@+id/tvLoginLink" (marginTop 24dp, marginBottom 32dp, text "Already have an account? Login", #00D2FF, 14sp) */}
        <div className="mt-6 mb-8 text-center">
          <Link
            to="/login"
            className="text-[14px] text-[#00D2FF] hover:underline font-semibold"
          >
            Already have an account? Login
          </Link>
        </div>

      </form>
    </div>
  );
}
