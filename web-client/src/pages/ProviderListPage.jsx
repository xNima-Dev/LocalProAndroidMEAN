import React, { useState, useEffect } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { ChevronLeft, Check, Loader2 } from 'lucide-react';
import { authAPI } from '../services/api';

const DEMO_PROVIDERS = [
  {
    _id: 'p1',
    name: 'Kasun Bandara',
    serviceCategory: 'Plumbing',
    rating: '4.8 (120)',
    hourlyRate: 1500,
    distance: '1.2 km away',
  },
  {
    _id: 'p2',
    name: 'Nuwan Perera',
    serviceCategory: 'Electrician',
    rating: '4.9 (85)',
    hourlyRate: 1800,
    distance: '2.5 km away',
  },
  {
    _id: 'p3',
    name: 'Dilshan Silva',
    serviceCategory: 'AC Repair',
    rating: '4.7 (64)',
    hourlyRate: 2000,
    distance: '3.1 km away',
  },
  {
    _id: 'p4',
    name: 'Supun Fernando',
    serviceCategory: 'Cleaning',
    rating: '4.9 (110)',
    hourlyRate: 1200,
    distance: '1.8 km away',
  },
];

export default function ProviderListPage() {
  const [searchParams] = useSearchParams();
  const categoryTitle = searchParams.get('category') || 'Available Providers';
  const categoryId = searchParams.get('categoryId') || '';

  const navigate = useNavigate();
  const [providers, setProviders] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    authAPI.getNearProviders(categoryTitle)
      .then((data) => {
        const list = data.providers || data.data || [];
        if (list.length > 0) {
          setProviders(list);
        } else {
          // Fallback matching demo providers
          const filtered = DEMO_PROVIDERS.filter(
            (p) => !categoryId || p.serviceCategory.toLowerCase().includes(categoryId.toLowerCase()) || categoryId.includes(p.serviceCategory.toLowerCase())
          );
          setProviders(filtered.length > 0 ? filtered : DEMO_PROVIDERS);
        }
      })
      .catch(() => {
        setProviders(DEMO_PROVIDERS);
      })
      .finally(() => setLoading(false));
  }, [categoryTitle, categoryId]);

  const handleBookNow = (provider) => {
    navigate('/booking-confirmation', {
      state: { provider, categoryTitle },
    });
  };

  return (
    <div className="min-h-screen bg-[#0F172A] flex flex-col max-w-md mx-auto pb-20">
      
      {/* Top App Bar (1:1 match to R.id.topBar in activity_provider_list.xml) */}
      <div className="h-[64px] bg-[#1E293B] px-4 flex items-center shadow-md z-10 sticky top-0">
        <button
          onClick={() => navigate(-1)}
          className="w-[32px] h-[32px] flex items-center justify-center text-white active:opacity-60"
        >
          <ChevronLeft className="w-8 h-8 text-white" />
        </button>

        <h1 className="text-[20px] font-bold text-white ml-4">
          {categoryTitle}
        </h1>
      </div>

      {/* Shadow Line under Top Bar */}
      <div className="h-[4px] bg-gradient-to-b from-black/40 to-transparent w-full" />

      {/* Providers List (1:1 match to item_provider.xml) */}
      <div className="flex-1 px-4 py-3 space-y-3">
        {loading ? (
          <div className="flex flex-col items-center justify-center py-24">
            <Loader2 className="w-8 h-8 text-[#00D2FF] animate-spin mb-3" />
            <p className="text-[14px] text-slate-400">Loading available providers...</p>
          </div>
        ) : providers.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-32 text-center">
            <p className="text-[18px] text-[#94A3B8]">No providers available</p>
          </div>
        ) : (
          providers.map((p) => {
            const pName = p.name || 'Provider Name';
            const initial = pName.charAt(0).toUpperCase();
            const rating = p.rating || '4.8 (120)';
            const rate = p.hourlyRate || p.providerProfile?.hourlyRate || '1,500';
            const distance = p.distance || '2.5 km away';

            return (
              <div
                key={p._id || p.id}
                className="bg-[#1E293B] rounded-[16px] p-4 shadow-lg flex items-center justify-between border border-slate-800"
              >
                {/* Left: Avatar + Details */}
                <div className="flex items-center gap-4">
                  {/* Avatar 56dp x 56dp with Verification Badge */}
                  <div className="relative w-[56px] h-[56px] rounded-full border-2 border-[#00D2FF] bg-[#0F172A] flex items-center justify-center shrink-0">
                    <span className="text-[24px] font-bold text-[#00D2FF]">
                      {initial}
                    </span>
                    <span className="absolute -bottom-1 -right-1 w-[18px] h-[18px] bg-[#00D2FF] rounded-full flex items-center justify-center">
                      <Check className="w-3 h-3 text-[#0F172A] stroke-[3]" />
                    </span>
                  </div>

                  {/* Details */}
                  <div className="flex flex-col">
                    <span className="text-[18px] font-bold text-white leading-tight">
                      {pName}
                    </span>
                    <span className="text-[14px] font-bold text-[#FBBF24] mt-1">
                      ⭐ {rating}
                    </span>
                    <div className="flex items-center gap-1.5 text-[13px] text-[#94A3B8] mt-1">
                      <span>LKR {rate}/hr</span>
                      <span>•</span>
                      <span>{distance}</span>
                    </div>
                  </div>
                </div>

                {/* Right: Book Now Button (1:1 match to btnBookNow) */}
                <button
                  onClick={() => handleBookNow(p)}
                  className="px-5 py-2 bg-[#00D2FF] hover:bg-[#00bfe8] text-[#0F172A] font-bold text-[14px] rounded-[20px] shadow transition-all active:scale-95"
                >
                  BOOK
                </button>
              </div>
            );
          })
        )}
      </div>

    </div>
  );
}
