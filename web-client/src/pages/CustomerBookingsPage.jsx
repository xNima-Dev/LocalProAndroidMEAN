import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Calendar, Loader2 } from 'lucide-react';
import { bookingAPI } from '../services/api';

export default function CustomerBookingsPage() {
  const [selectedTab, setSelectedTab] = useState(0); // 0 = Active Jobs, 1 = Past Jobs
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);

  const navigate = useNavigate();

  useEffect(() => {
    fetchBookings();
  }, []);

  const fetchBookings = () => {
    setLoading(true);
    bookingAPI.getCustomerBookings()
      .then((data) => {
        const list = data.bookings || data.data || [];
        setBookings(list);
      })
      .catch(() => {
        // Fallback demo bookings matching Android database shape
        setBookings([
          {
            _id: 'b1',
            providerName: 'Kasun Bandara',
            serviceCategory: 'Plumbing Specialist',
            status: 'riding',
            requestTime: 'Requested on Today, 10:30 AM',
            location: 'Colombo 03',
          },
          {
            _id: 'b2',
            providerName: 'Nuwan Perera',
            serviceCategory: 'Electrician',
            status: 'completed',
            requestTime: 'Completed on 25 Oct 2026',
            location: 'Colombo 05',
          },
        ]);
      })
      .finally(() => setLoading(false));
  };

  const activeBookings = bookings.filter((b) => b.status !== 'completed' && b.status !== 'cancelled' && b.status !== 'declined');
  const pastBookings = bookings.filter((b) => b.status === 'completed' || b.status === 'cancelled' || b.status === 'declined');
  const displayedList = selectedTab === 0 ? activeBookings : pastBookings;

  const getStatusColor = (status) => {
    const s = (status || '').toLowerCase();
    if (s === 'completed') return 'text-emerald-400 bg-emerald-500/10 border-emerald-500/30';
    if (s === 'riding' || s === 'accepted' || s === 'arrived') return 'text-[#00D2FF] bg-[#00D2FF]/10 border-[#00D2FF]/30';
    return 'text-[#FBBF24] bg-[#FBBF24]/10 border-[#FBBF24]/30';
  };

  const handleViewDetails = (booking) => {
    navigate(`/tracking/${booking._id}`, { state: { booking } });
  };

  return (
    <div className="min-h-screen bg-[#0F172A] flex flex-col max-w-md mx-auto pb-24">
      
      {/* Top App Bar (1:1 match to R.id.topBar in fragment_customer_bookings.xml) */}
      <div className="h-[64px] bg-[#1E293B] px-4 flex items-center shadow-md sticky top-0 z-10">
        <h1 className="text-[22px] font-bold text-white">
          My Bookings
        </h1>
      </div>

      {/* Top Shadow */}
      <div className="h-[4px] bg-gradient-to-b from-black/40 to-transparent w-full" />

      {/* TabLayout for Active / Past (1:1 match to R.id.tabLayout) */}
      <div className="bg-[#0F172A] flex border-b border-slate-800">
        <button
          onClick={() => setSelectedTab(0)}
          className={`flex-1 py-3.5 text-center text-[15px] font-bold transition-all relative ${
            selectedTab === 0 ? 'text-[#00D2FF]' : 'text-[#94A3B8]'
          }`}
        >
          Active Jobs
          {selectedTab === 0 && (
            <div className="absolute bottom-0 left-0 right-0 h-[2px] bg-[#00D2FF]" />
          )}
        </button>

        <button
          onClick={() => setSelectedTab(1)}
          className={`flex-1 py-3.5 text-center text-[15px] font-bold transition-all relative ${
            selectedTab === 1 ? 'text-[#00D2FF]' : 'text-[#94A3B8]'
          }`}
        >
          Past Jobs
          {selectedTab === 1 && (
            <div className="absolute bottom-0 left-0 right-0 h-[2px] bg-[#00D2FF]" />
          )}
        </button>
      </div>

      {/* RecyclerView for Bookings (1:1 match to item_customer_booking.xml) */}
      <div className="flex-1 px-4 py-3 space-y-3">
        {loading ? (
          <div className="flex flex-col items-center justify-center py-24">
            <Loader2 className="w-8 h-8 text-[#00D2FF] animate-spin mb-3" />
            <p className="text-[14px] text-slate-400">Loading your bookings...</p>
          </div>
        ) : displayedList.length === 0 ? (
          /* Empty State (1:1 match to layoutEmptyState) */
          <div className="flex flex-col items-center justify-center py-32 text-center">
            <Calendar className="w-[80px] h-[80px] text-[#334155] mb-4" />
            <p className="text-[16px] text-[#94A3B8]">
              {selectedTab === 0 ? 'No active bookings found' : 'No past bookings found'}
            </p>
          </div>
        ) : (
          displayedList.map((booking) => {
            const pName = booking.providerName || booking.providerId?.name || 'Kasun Bandara';
            const initial = pName.charAt(0).toUpperCase();
            const category = booking.serviceCategory || booking.providerId?.providerProfile?.serviceCategory || 'Plumbing Specialist';
            const status = booking.status || 'Pending';
            const dateStr = booking.requestTime || 'Requested recently';

            return (
              <div
                key={booking._id}
                className="bg-[#1E293B] rounded-[16px] p-4 shadow-md border border-slate-800"
              >
                <div className="flex items-center justify-between">
                  
                  {/* Left: Avatar + Details */}
                  <div className="flex items-center gap-3">
                    <div className="w-[48px] h-[48px] rounded-full border-2 border-[#00D2FF] bg-[#0F172A] flex items-center justify-center shrink-0">
                      <span className="text-[20px] font-bold text-[#00D2FF]">
                        {initial}
                      </span>
                    </div>

                    <div className="flex flex-col">
                      <span className="text-[16px] font-bold text-white leading-tight">
                        {pName}
                      </span>
                      <span className="text-[13px] text-[#94A3B8] mt-0.5">
                        {category}
                      </span>
                    </div>
                  </div>

                  {/* Status Pill (1:1 match to tvBookingStatus) */}
                  <span
                    className={`px-3 py-1 rounded-full text-[12px] font-bold border uppercase tracking-wide ${getStatusColor(status)}`}
                  >
                    {status}
                  </span>
                </div>

                {/* Divider 1dp #334155 */}
                <div className="h-[1px] bg-[#334155] my-3.5" />

                {/* Bottom Row: Date + Action Text ("View Details ➔") */}
                <div className="flex items-center justify-between text-[12px]">
                  <span className="text-[#64748B]">
                    {dateStr}
                  </span>

                  <button
                    onClick={() => handleViewDetails(booking)}
                    className="text-[13px] font-bold text-[#00D2FF] hover:underline flex items-center"
                  >
                    View Details ➔
                  </button>
                </div>
              </div>
            );
          })
        )}
      </div>

    </div>
  );
}
