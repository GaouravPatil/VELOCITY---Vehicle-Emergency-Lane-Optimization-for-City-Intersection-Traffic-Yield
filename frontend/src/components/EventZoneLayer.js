import { Circle, Popup, Marker } from 'react-leaflet';
import L from 'leaflet';

const EVENT_CONFIG = {
  PROTEST:    { color: '#ef4444', emoji: '✊', label: 'Protest',      bg: '#1c0404' },
  RALLY:      { color: '#f97316', emoji: '📢', label: 'Rally',        bg: '#1c0b04' },
  VIP_CONVOY: { color: '#a855f7', emoji: '🚗', label: 'VIP Convoy',   bg: '#120418' },
  EXAM:       { color: '#3b82f6', emoji: '📝', label: 'Exam Zone',    bg: '#040c1c' },
  FESTIVAL:   { color: '#ec4899', emoji: '🎉', label: 'Festival',     bg: '#1c0410' },
  ACCIDENT:   { color: '#dc2626', emoji: '⚠️', label: 'Accident',     bg: '#1c0202' },
};

const SEVERITY_OPACITY = {
  LOW: 0.10, MEDIUM: 0.16, HIGH: 0.22, CRITICAL: 0.30,
};

function createEventIcon(event) {
  const cfg = EVENT_CONFIG[event.type] || EVENT_CONFIG.RALLY;
  return L.divIcon({
    html: `
      <div style="
        width:36px; height:36px;
        background:${cfg.bg};
        border:2px solid ${cfg.color};
        border-radius:50%;
        display:flex; align-items:center; justify-content:center;
        font-size:16px;
        box-shadow:0 0 12px ${cfg.color}80;
        animation:eventBlink 2s infinite alternate;
      ">${cfg.emoji}</div>`,
    className: '',
    iconSize:   [36, 36],
    iconAnchor: [18, 18],
  });
}

export default function EventZoneLayer({ events }) {
  if (!events || events.length === 0) return null;

  return (
    <>
      {events.map(event => {
        const cfg = EVENT_CONFIG[event.type] || EVENT_CONFIG.RALLY;
        const fillOpacity = SEVERITY_OPACITY[event.severity] || 0.15;

        return (
          <div key={event.id}>
            {/* Shaded zone circle */}
            <Circle
              center={[event.lat, event.lng]}
              radius={event.radiusKm * 1000}
              pathOptions={{
                color: cfg.color,
                fillColor: cfg.color,
                fillOpacity,
                weight: 2,
                dashArray: event.severity === 'CRITICAL' ? '0' : '8 5',
              }}
            />

            {/* Icon marker at centre */}
            <Marker
              position={[event.lat, event.lng]}
              icon={createEventIcon(event)}
            >
              <Popup>
                <div style={{
                  minWidth: 230, fontFamily: 'Inter, sans-serif',
                  color: '#e2e8f0', padding: 0,
                }}>
                  <div style={{
                    background: cfg.bg,
                    padding: '10px 14px',
                    borderRadius: '10px 10px 0 0',
                    borderBottom: `2px solid ${cfg.color}`,
                    fontWeight: 700, fontSize: 13,
                    display: 'flex', justifyContent: 'space-between',
                  }}>
                    <span>{cfg.emoji} {event.name}</span>
                    <span style={{
                      background: cfg.color, color: '#000',
                      borderRadius: 6, padding: '2px 8px',
                      fontSize: 10, fontWeight: 800,
                    }}>{event.severity}</span>
                  </div>
                  <div style={{
                    background: '#0f172a',
                    padding: '10px 14px',
                    borderRadius: '0 0 10px 10px',
                    fontSize: 11, lineHeight: 1.9,
                  }}>
                    <strong style={{ color: '#facc15' }}>Type:</strong>{' '}
                    {cfg.label}<br />
                    <strong style={{ color: '#facc15' }}>Location:</strong>{' '}
                    {event.location}<br />
                    <strong style={{ color: '#facc15' }}>Radius:</strong>{' '}
                    {event.radiusKm} km affected<br />
                    <strong style={{ color: '#facc15' }}>Clears at:</strong>{' '}
                    {event.expectedClearTime}<br />
                    <div style={{
                      marginTop: 8, fontSize: 10, color: '#94a3b8',
                      lineHeight: 1.6, borderTop: '1px solid #1e293b', paddingTop: 6,
                    }}>
                      {event.description}
                    </div>
                    <div style={{
                      marginTop: 8, background: '#dc262620',
                      borderRadius: 6, padding: '4px 8px',
                      fontSize: 10, color: '#f87171', fontWeight: 600,
                    }}>
                      🚑 Ambulance rerouting active
                    </div>
                  </div>
                </div>
              </Popup>
            </Marker>
          </div>
        );
      })}
    </>
  );
}
