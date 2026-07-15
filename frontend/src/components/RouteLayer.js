import { GeoJSON, Marker, Popup } from 'react-leaflet';
import L from 'leaflet';

const C = {
  navy:  '#0B1849',
  green: '#124D1C',
  gold:  '#E4B028',
  cream: '#EBEDE3',
};

function pinIcon(bgColor, borderColor, label) {
  return L.divIcon({
    html: `<div style="
      background: ${bgColor};
      color: ${bgColor === C.cream ? C.navy : C.cream};
      padding: 6px 12px;
      border-radius: 14px;
      font-size: 12px;
      font-weight: 800;
      font-family: Inter, sans-serif;
      white-space: nowrap;
      border: 3px solid ${borderColor};
      box-shadow: 0 4px 16px rgba(0,0,0,0.25);
      letter-spacing: 0.02em;
    ">${label}</div>`,
    className: '',
    iconAnchor: [40, 14],
  });
}

export default function RouteLayer({ routes, activeRoute, startPos, endPos }) {
  if (!routes || routes.length === 0) return null;

  return (
    <>
      {routes.map((route, i) => {
        if (!route.geometry) return null;
        const isActive = activeRoute === i;

        // Wrap geometry as GeoJSON Feature if it's just a bare geometry
        const geojsonData = route.geometry.type === 'Feature' || route.geometry.type === 'FeatureCollection'
          ? route.geometry
          : { type: 'Feature', geometry: route.geometry, properties: {} };

        return (
          <GeoJSON
            key={`route-${i}-${JSON.stringify(route.geometry.coordinates?.[0] || [])}`}
            data={geojsonData}
            style={{
              color: route.color,
              weight: isActive ? 7 : 4,
              opacity: isActive ? 1 : 0.5,
              dashArray: route.type === 'EMERGENCY_AWARE' ? '12 8' : null,
              lineCap: 'round',
              lineJoin: 'round',
            }}
          />
        );
      })}

      {startPos && (
        <Marker position={startPos} icon={pinIcon(C.green, C.gold, '📍 Start')}>
          <Popup>
            <div style={{ fontFamily: 'Inter, sans-serif', fontWeight: 600, color: C.navy }}>
              Start Location
            </div>
          </Popup>
        </Marker>
      )}
      {endPos && (
        <Marker position={endPos} icon={pinIcon('#c0392b', C.gold, '🏁 Destination')}>
          <Popup>
            <div style={{ fontFamily: 'Inter, sans-serif', fontWeight: 600, color: C.navy }}>
              Destination
            </div>
          </Popup>
        </Marker>
      )}
    </>
  );
}
