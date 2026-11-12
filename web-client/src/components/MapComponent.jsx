import React, { useEffect, useRef } from 'react';

export default function MapComponent({ center = [6.9271, 79.8612], zoom = 14, markers = [], route = null, className = "w-full h-full" }) {
  const mapContainerRef = useRef(null);
  const mapInstanceRef = useRef(null);
  const markerGroupRef = useRef(null);
  const routeLayerRef = useRef(null);

  useEffect(() => {
    if (!mapContainerRef.current || !window.L) return;

    if (!mapInstanceRef.current) {
      const map = window.L.map(mapContainerRef.current, {
        zoomControl: false,
        attributionControl: false,
      }).setView(center, zoom);

      window.L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        className: 'dark-tiles',
        maxZoom: 19,
      }).addTo(map);

      mapInstanceRef.current = map;
      markerGroupRef.current = window.L.layerGroup().addTo(map);
      routeLayerRef.current = window.L.layerGroup().addTo(map);
    } else {
      mapInstanceRef.current.setView(center, zoom);
    }
  }, [center, zoom]);

  useEffect(() => {
    if (!mapInstanceRef.current || !window.L || !markerGroupRef.current) return;

    markerGroupRef.current.clearLayers();

    markers.forEach((m) => {
      const isCust = m.isCustomer;
      const color = isCust ? '#00D2FF' : '#10B981';
      const iconHtml = `
        <div style="
          width: 34px;
          height: 34px;
          background-color: #0F172A;
          border: 3px solid ${color};
          border-radius: 50%;
          box-shadow: 0 0 14px ${color}88;
          display: flex;
          align-items: center;
          justify-content: center;
          font-size: 14px;
        ">
          ${isCust ? '📍' : '🛠️'}
        </div>
      `;

      const customIcon = window.L.divIcon({
        className: 'custom-map-marker',
        html: iconHtml,
        iconSize: [34, 34],
        iconAnchor: [17, 17],
      });

      const marker = window.L.marker([m.lat, m.lng], { icon: customIcon }).addTo(markerGroupRef.current);
      if (m.title) marker.bindPopup(`<strong style="color:#0F172A">${m.title}</strong>`);
    });

    // Draw route if provided
    if (routeLayerRef.current) {
      routeLayerRef.current.clearLayers();
      if (route && route.length >= 2) {
        window.L.polyline(route, {
          color: '#00D2FF',
          weight: 5,
          opacity: 0.85,
          dashArray: '8, 8',
        }).addTo(routeLayerRef.current);
      }
    }
  }, [markers, route]);

  return <div ref={mapContainerRef} className={className} />;
}
