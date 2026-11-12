import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { authAPI } from '../services/api';
import MapComponent from '../components/MapComponent';

// Categories matching Android CustomerHomeFragment.java & CategorySelectionActivity.java 100%
const CATEGORIES = [
  { id: 'ac-repair', title: 'AC Repair', sinhala: 'වායුසමීකරණ', emoji: '❄️' },
  { id: 'appliance-repair', title: 'Appliance', sinhala: 'විදුලි උපකරණ', emoji: '🔌' },
  { id: 'cleaning', title: 'Cleaning', sinhala: 'පිරිසිදුකිරීම්', emoji: '🧹' },
  { id: 'electrician', title: 'Electrician', sinhala: 'විදුලිවැඩ', emoji: '⚡' },
  { id: 'plumbing', title: 'Plumbing', sinhala: 'නලපද්ධති', emoji: '🚰' },
  { id: 'carpentry', title: 'Carpentry', sinhala: 'වඩුවැඩ', emoji: '🪚' },
  { id: 'painting', title: 'Painting', sinhala: 'තීන්ත ආලේපනය', emoji: '🎨' },
  { id: 'cctv-installation', title: 'CCTV Camera', sinhala: 'කැමරා සවිකිරීම', emoji: '📷' },
  { id: 'gardening', title: 'Gardening', sinhala: 'ගෙවතු අලංකරණය', emoji: '🏡' },
  { id: 'masonry', title: 'Masonry', sinhala: 'මේසන්වැඩ', emoji: '🧱' },
  { id: 'electronic-repair', title: 'Electronic Repair', sinhala: 'ඉලෙක්ට්‍රොනික', emoji: '📺' },
];

export default function CustomerHomePage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [providerMarkers, setProviderMarkers] = useState([]);
  const [searchFilter, setSearchFilter] = useState('');

  const name = user?.name || localStorage.getItem('customer_name') || 'Customer';
  const initial = name ? name.charAt(0).toUpperCase() : 'C';

  useEffect(() => {
    // Fetch nearby providers to display real markers on the map (just like CustomerHomeFragment.java)
    authAPI.getNearProviders()
      .then((data) => {
        const list = data.providers || data.data || [];
        const markers = list.map((p) => {
          const coords = p.location?.coordinates || [79.8612, 6.9271];
          return {
            lat: coords[1],
            lng: coords[0],
            title: p.name,
            isProvider: true,
          };
        });
        setProviderMarkers(markers);
      })
      .catch(() => {
        // Fallback demo map pins around Colombo
        setProviderMarkers([
          { lat: 6.9271, lng: 79.8612, title: 'Kasun Bandara (Plumber)', isProvider: true },
          { lat: 6.9315, lng: 79.8550, title: 'Nuwan Perera (Electrician)', isProvider: true },
          { lat: 6.9180, lng: 79.8690, title: 'Dilshan Silva (AC Repair)', isProvider: true },
        ]);
      });
  }, []);

  const handleCategoryClick = (category) => {
    // Navigates to ProviderListActivity (1:1 match with Android intent)
    navigate(`/providers?category=${encodeURIComponent(category.title)}&categoryId=${category.id}`);
  };

  const filteredCategories = CATEGORIES.filter(
    (c) =>
      c.title.toLowerCase().includes(searchFilter.toLowerCase()) ||
      c.sinhala.includes(searchFilter)
  );

  return (
    <div className="relative w-full h-[calc(100vh-64px)] md:h-[calc(100vh-64px)] overflow-hidden bg-[#0F172A]">
      
      {/* Background Google Map Fragment (1:1 match to R.id.customer_map) */}
      <div className="absolute inset-0 z-0">
        <MapComponent
          center={[6.9271, 79.8612]}
          zoom={14}
          markers={[
            { lat: 6.9271, lng: 79.8612, title: 'My Location', isCustomer: true },
            ...providerMarkers,
          ]}
        />
      </div>

      {/* Top Overlay (Greeting) (1:1 match to fragment_customer_home.xml) */}
      <div className="absolute top-0 left-0 right-0 z-10 bg-[#88000000] backdrop-blur-sm p-5 flex items-center">
        {/* FrameLayout 48dp x 48dp */}
        <div className="w-[48px] h-[48px] rounded-full border-2 border-[#00D2FF] bg-[#0F172A] flex items-center justify-center mr-4 shrink-0 shadow-lg shadow-[#00D2FF]/20">
          <span className="text-[20px] font-bold text-[#00D2FF]">
            {initial}
          </span>
        </div>

        {/* Text Column */}
        <div className="flex flex-col">
          <span className="text-[14px] text-slate-300">
            Good Morning,
          </span>
          <span className="text-[18px] font-bold text-white leading-tight">
            {name}
          </span>
        </div>
      </div>

      {/* Bottom Sheet / Card for Categories (1:1 match to CardView in fragment_customer_home.xml) */}
      <div className="absolute bottom-0 left-0 right-0 z-20 bg-[#0F172A] rounded-t-[24dp] shadow-2xl border-t border-slate-800/80 pt-4 pb-20 md:pb-6 px-5 max-w-2xl mx-auto">
        
        {/* Drag handle (40dp x 4dp #334155) */}
        <div className="w-[40px] h-[4px] bg-[#334155] rounded-full mx-auto mb-4" />

        {/* TextView "What service do you need?" (20sp bold white) */}
        <h2 className="text-[20px] font-bold text-white mb-3">
          What service do you need?
        </h2>

        {/* Search Bar (1:1 match to bg_search_bar.xml, 50dp height, #1E293B) */}
        <div className="h-[50px] bg-[#1E293B] rounded-[12px] px-4 flex items-center mb-5 border border-slate-700/60 shadow-inner">
          <span className="text-[18px] mr-3">🔍</span>
          <input
            type="text"
            value={searchFilter}
            onChange={(e) => setSearchFilter(e.target.value)}
            placeholder="Search e.g., Electrician, Cleaning..."
            className="w-full bg-transparent text-[14px] text-white placeholder-slate-400 focus:outline-none"
          />
        </div>

        {/* TextView "Quick Categories" (16sp bold) */}
        <h3 className="text-[16px] font-bold text-slate-200 mb-3">
          Quick Categories
        </h3>

        {/* Horizontal Categories RecyclerView (1:1 match to item_category.xml) */}
        <div className="flex gap-3 overflow-x-auto pb-2 scrollbar-none snap-x">
          {filteredCategories.map((cat) => (
            <button
              key={cat.id}
              onClick={() => handleCategoryClick(cat)}
              className="shrink-0 w-[116px] h-[120px] bg-[#1E293B] hover:bg-slate-800 border border-slate-700/60 rounded-[16px] p-2 flex flex-col items-center justify-center shadow-lg transition-transform active:scale-95 text-center group"
            >
              {/* tvCategoryEmoji (32sp) */}
              <span className="text-[32px] group-hover:scale-110 transition-transform">
                {cat.emoji}
              </span>

              {/* tvCategoryTitle (14sp bold white) */}
              <span className="text-[13px] font-bold text-white mt-1 leading-tight line-clamp-1">
                {cat.title}
              </span>

              {/* tvCategorySinhala (12sp #94A3B8) */}
              <span className="text-[11px] text-[#94A3B8] mt-0.5 leading-none">
                ({cat.sinhala})
              </span>
            </button>
          ))}
        </div>

      </div>

    </div>
  );
}
