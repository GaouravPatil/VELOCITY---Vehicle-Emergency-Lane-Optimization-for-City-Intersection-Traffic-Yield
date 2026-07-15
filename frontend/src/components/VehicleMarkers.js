import { Marker, Popup, Circle, Polyline } from 'react-leaflet';
import L from 'leaflet';

const C = {
  navy:  '#0B1849',
  green: '#124D1C',
  gold:  '#E4B028',
  cream: '#EBEDE3',
};

const VEHICLE_ICONS = {
  AMBULANCE: { emoji: '🚑', color: '#e74c3c', bg: C.cream,  label: 'Ambulance' },
  FIRE:      { emoji: '🚒', color: '#f97316', bg: C.navy,   label: 'Fire Brigade' },
  POLICE:    { emoji: '🚓', color: '#3b82f6', bg: C.cream,  label: 'Police' },
};

function createVehicleIcon(type, heading) {
  const cfg = VEHICLE_ICONS[type] || { emoji: '🚨', color: C.gold, bg: C.cream };
  const rotate = heading ? `transform: rotate(${heading}deg);` : '';
  return L.divIcon({
    html: `
      <div style="
        position:relative;
        width:44px; height:44px;
      ">
        <div style="
          font-size:22px;
          background:${cfg.bg};
          border-radius:50%;
          width:44px; height:44px;
          display:flex; align-items:center; justify-content:center;
          border:3px solid ${cfg.color};
          box-shadow:0 4px 18px rgba(0,0,0,0.3), 0 0 14px ${cfg.color}60;
          animation:vehiclePulse 1.8s infinite alternate;
        ">${cfg.emoji}</div>
        <div style="
          position:absolute; top:-10px; left:50%; transform:translateX(-50%);
          width:0; height:0;
          border-left:5px solid transparent;
          border-right:5px solid transparent;
          border-bottom:10px solid ${cfg.color};
          ${rotate}
          opacity:0.8;
        "></div>
      </div>`,
    className: '',
    iconSize:   [44, 44],
    iconAnchor: [22, 22],
  });
}

export default function VehicleMarkers({ vehicles, showCorridors, trails = {} }) {
  return (
    <>
      {vehicles.map(v => {
        const cfg = VEHICLE_ICONS[v.type] || VEHICLE_ICONS.AMBULANCE;
        const trail = trails[v.id] || [];

        return (
          <div key={v.id}>
            {/* Breadcrumb trail */}
            {trail.length > 1 && (
              <Polyline
                positions={trail.map(p => [p[0], p[1]])}
                pathOptions={{
                  color: cfg.color,
                  weight: 2,
                  opacity: 0.4,
                  dashArray: '4 6',
                }}
              />
            )}

            <Marker
              position={[v.lat, v.lng]}
              icon={createVehicleIcon(v.type, v.heading)}
            >
              <Popup>
                <div style={{
                  minWidth: 210, fontFamily: 'Inter, sans-serif',
                  color: C.cream, padding: 0,
                }}>
                  <div style={{
                    background: cfg.color,
                    padding: '10px 14px',
                    borderRadius: '10px 10px 0 0',
                    fontWeight: 700, fontSize: 15, display: 'flex', gap: 8, alignItems: 'center',
                  }}>
                    {cfg.emoji} {cfg.label}
                  </div>
                  <div style={{
                    background: C.navy, padding: '10px 14px',
                    borderRadius: '0 0 10px 10px',
                    fontSize: 12, lineHeight: 1.8,
                  }}>
                    <strong style={{ color: C.gold }}>ID:</strong> {v.id}<br />
                    <strong style={{ color: C.gold }}>Speed:</strong> {Math.round(v.speed)} km/h<br />
                    <strong style={{ color: C.gold }}>Status:</strong>{' '}
                    <span style={{ color: '#4ade80' }}>{v.status}</span><br />
                    <strong style={{ color: C.gold }}>Heading to:</strong> {v.destination}<br />
                    <strong style={{ color: C.gold }}>Bearing:</strong> {Math.round(v.heading)}°
                  </div>
                </div>
              </Popup>
            </Marker>

            {/* 500m CCTV detection radius */}
            {showCorridors && (
              <Circle
                center={[v.lat, v.lng]}
                radius={500}
                pathOptions={{
                  color: cfg.color,
                  fillColor: cfg.color,
                  fillOpacity: 0.05,
                  dashArray: '6 4',
                  weight: 1.5,
                }}
              />
            )}

            {/* 2km priority corridor */}
            {showCorridors && (
              <Circle
                center={[v.lat, v.lng]}
                radius={2000}
                pathOptions={{
                  color: cfg.color,
                  fillColor: cfg.color,
                  fillOpacity: 0.03,
                  dashArray: '10 8',
                  weight: 1,
                }}
              />
            )}
          </div>
        );
      })}
    </>
  );
}
