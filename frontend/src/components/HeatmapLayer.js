import { useEffect, useRef } from 'react';
import { useMap } from 'react-leaflet';
import L from 'leaflet';
import 'leaflet.heat';

export default function HeatmapLayer({ points, type }) {
  const map = useMap();
  const heatLayerRef = useRef(null);

  // Color gradient per type
  const gradients = {
    CROWD:    { 0.2: '#00f', 0.4: '#0ff', 0.6: '#0f0', 0.8: '#ff0', 1.0: '#f00' },
    VEHICLE:  { 0.2: '#1a0033', 0.5: '#6600cc', 0.8: '#ff00ff', 1.0: '#ffffff' },
    INCIDENT: { 0.2: '#ff6600', 0.6: '#ff3300', 1.0: '#ff0000' },
    ALL:      { 0.2: '#00f', 0.4: '#0ff', 0.6: '#0f0', 0.8: '#ff0', 1.0: '#f00' },
  };

  useEffect(() => {
    if (!points || points.length === 0) return;

    const heatData = points.map(p => [p.lat, p.lng, p.intensity]);

    if (heatLayerRef.current) {
      map.removeLayer(heatLayerRef.current);
    }

    heatLayerRef.current = L.heatLayer(heatData, {
      radius: 35,
      blur: 25,
      maxZoom: 16,
      max: 1.0,
      gradient: gradients[type] || gradients.ALL,
    }).addTo(map);

    return () => {
      if (heatLayerRef.current) {
        map.removeLayer(heatLayerRef.current);
      }
    };
  }, [points, map, type]);

  return null;
}
