import React, { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { ChevronLeft, Check, Loader2 } from 'lucide-react';
import { bookingAPI } from '../services/api';

export default function BookingConfirmationPage() {
  const location = useLocation();
  const navigate = useNavigate();

  const provider = location.state?.provider || {
    _id: 'p1',
    name: 'Kasun Bandara',
    serviceCategory: 'Plumbing Specialist',
    rating: '4.8',
    hourlyRate: 1500,
  };

  const [jobDescription, setJobDescription] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const pName = provider.name || 'Provider Name';
  const initial = pName.charAt(0).toUpperCase();
  const category = provider.serviceCategory || provider.providerProfile?.serviceCategory || 'Specialist';
  const rate = provider.hourlyRate || provider.providerProfile?.hourlyRate || '1,500';

  const handleConfirmBooking = async () => {
    if (!jobDescription.trim()) {
      setError('Please provide a brief job description.');
      return;
    }
    setError('');
    setLoading(true);

    try {
      const res = await bookingAPI.createBooking({
        providerId: provider._id || provider.id,
        serviceCategory: category,
        notes: jobDescription,
        totalAmount: rate,
      });

      const bookingId = res.booking?._id || res._id || 'new-booking';
      navigate(`/tracking/${bookingId}`, {
        state: { booking: res.booking || { ...provider, status: 'pending', notes: jobDescription } },
      });
    } catch (err) {
      setError(err.message || 'Failed to confirm booking.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#0F172A] flex flex-col justify-between max-w-md mx-auto">
      
      {/* Top App Bar (1:1 match to R.id.topBar in activity_booking_confirmation.xml) */}
      <div className="h-[64px] bg-[#1E293B] px-4 flex items-center shadow-md sticky top-0 z-10">
        <button
          onClick={() => navigate(-1)}
          className="w-[32px] h-[32px] flex items-center justify-center text-white active:opacity-60"
        >
          <ChevronLeft className="w-8 h-8 text-white" />
        </button>

        <h1 className="text-[20px] font-bold text-white ml-4">
          Booking Details
        </h1>
      </div>

      {/* Top Shadow */}
      <div className="h-[4px] bg-gradient-to-b from-black/40 to-transparent w-full" />

      {/* Scrollable Content */}
      <div className="flex-1 px-4 py-4 space-y-4">
        {error && (
          <div className="p-3 rounded-lg bg-rose-500/15 border border-rose-500/40 text-rose-400 text-xs font-medium">
            {error}
          </div>
        )}

        {/* Provider Profile Summary Card (1:1 match to CardView) */}
        <div className="bg-[#1E293B] rounded-[16px] p-4 shadow-md border border-slate-800">
          <div className="flex items-center gap-4">
            
            {/* Avatar 64dp x 64dp */}
            <div className="relative w-[64px] h-[64px] rounded-full border-2 border-[#00D2FF] bg-[#0F172A] flex items-center justify-center shrink-0">
              <span className="text-[28px] font-bold text-[#00D2FF]">
                {initial}
              </span>
              <span className="absolute -bottom-1 -right-1 w-[20px] h-[20px] bg-[#00D2FF] rounded-full flex items-center justify-center">
                <Check className="w-3.5 h-3.5 text-[#0F172A] stroke-[3]" />
              </span>
            </div>

            {/* Details */}
            <div className="flex flex-col">
              <h2 className="text-[20px] font-bold text-white leading-tight">
                {pName}
              </h2>
              <span className="text-[14px] text-[#00D2FF] mt-1 font-semibold">
                {category}
              </span>
              {/* Stats Row */}
              <div className="flex items-center gap-2 mt-2 text-[14px]">
                <span className="font-bold text-[#FBBF24]">⭐ 4.8</span>
                <span className="text-[#64748B]">•</span>
                <span className="text-[#94A3B8]">LKR {rate}/hr</span>
              </div>
            </div>

          </div>
        </div>

        {/* Job Description Card (1:1 match to CardView) */}
        <div className="bg-[#1E293B] rounded-[16px] p-4 shadow-md border border-slate-800">
          <h3 className="text-[16px] font-bold text-white mb-3">
            Job Description
          </h3>
          <textarea
            rows="5"
            id="etJobDescription"
            value={jobDescription}
            onChange={(e) => setJobDescription(e.target.value)}
            placeholder="Describe the issue you're facing. E.g., The sink pipe is leaking heavily..."
            className="w-full h-[120px] bg-[#0F172A] border border-slate-700 rounded-xl p-3 text-white placeholder-[#64748B] text-[14px] focus:outline-none focus:border-[#00D2FF] resize-none"
          />
        </div>

      </div>

      {/* Bottom Action Bar (1:1 match to R.id.bottomBar) */}
      <div className="bg-[#1E293B] p-4 shadow-2xl border-t border-slate-800">
        <div className="flex items-center justify-between mb-3 text-[14px]">
          <span className="text-[#94A3B8]">Estimated Call-out Fee</span>
          <span className="text-[16px] font-bold text-white">LKR {rate}</span>
        </div>

        {/* MaterialButton id="@+id/btnConfirmBooking" */}
        <button
          onClick={handleConfirmBooking}
          disabled={loading}
          className="w-full h-[56px] bg-[#00D2FF] hover:bg-[#00bfe8] text-[#0F172A] font-bold text-[16px] rounded-[12px] shadow-lg flex items-center justify-center transition-all disabled:opacity-50"
        >
          {loading ? (
            <div className="flex items-center gap-2">
              <Loader2 className="w-5 h-5 animate-spin" />
              <span>CONFIRMING...</span>
            </div>
          ) : (
            'CONFIRM BOOKING'
          )}
        </button>
      </div>

    </div>
  );
}
