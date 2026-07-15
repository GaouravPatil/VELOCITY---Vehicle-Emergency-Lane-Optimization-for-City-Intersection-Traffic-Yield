import { Marker, Popup } from 'react-leaflet';
import L from 'leaflet';

const READINESS_CONFIG = {
  READY:      { color: '#22c55e', label: 'READY',      bg: '#052e16', emoji: '✅' },
  PREPARING:  { color: '#eab308', label: 'PREPARING',  bg: '#1c1404', emoji: '⚡' },
  BUSY:       { color: '#ef4444', label: 'BUSY',        bg: '#1c0404', emoji: '🔴' },
  DIVERT:     { color: '#a855f7', label: 'DIVERT',     bg: '#120418', emoji: '↗️' },
};

function createHospitalIcon(hospital) {
  const cfg = READINESS_CONFIG[hospital.readinessStatus] || READINESS_CONFIG.READY;
  const hasincoming = hospital.incomingAmbulanceId;
  return L.divIcon({
    html: `
      <div style="
        width:38px; height:38px;
        background:#0f172a;
        border:2.5px solid ${cfg.color};
        border-radius:8px;
        display:flex; align-items:center; justify-content:center;
        font-size:18px;
        box-shadow:0 0 ${hasincoming ? 16 : 8}px ${cfg.color}80;
        ${hasincoming ? 'animation:hospitalPulse 1s infinite alternate;' : ''}
      ">🏥</div>`,
    className: '',
    iconSize:   [38, 38],
    iconAnchor: [19, 38],
  });
}

export default function HospitalMarkers({ hospitals, onSetReadiness }) {
  if (!hospitals || hospitals.length === 0) return null;

  return (
    <>
      {hospitals.map(h => {
        const cfg = READINESS_CONFIG[h.readinessStatus] || READINESS_CONFIG.READY;
        const hasIncoming = !!h.incomingAmbulanceId;

        return (
          <Marker
            key={h.id}
            position={[h.lat, h.lng]}
            icon={createHospitalIcon(h)}
          >
            <Popup minWidth={250}>
              <div style={{
                minWidth: 250, fontFamily: 'Inter, sans-serif',
                color: '#e2e8f0', padding: 0,
              }}>
                <div style={{
                  background: '#0f172a',
                  padding: '10px 14px',
                  borderRadius: '10px 10px 0 0',
                  borderBottom: `2px solid ${cfg.color}`,
                  fontWeight: 700, fontSize: 13,
                }}>
                  🏥 {h.name}
                </div>
                <div style={{
                  background: '#0f172a',
                  padding: '10px 14px',
                  borderRadius: '0 0 10px 10px',
                  fontSize: 11, lineHeight: 1.9,
                }}>
                  {/* Readiness status */}
                  <div style={{
                    background: cfg.bg,
                    border: `1px solid ${cfg.color}`,
                    borderRadius: 6, padding: '4px 8px', marginBottom: 8,
                    display: 'flex', justifyContent: 'space-between',
                    alignItems: 'center',
                  }}>
                    <span style={{ color: cfg.color, fontWeight: 700 }}>
                      {cfg.emoji} {cfg.label}
                    </span>
                    <span style={{ color: '#94a3b8', fontSize: 10 }}>
                      {h.availableBeds}/{h.totalBeds} beds
                    </span>
                  </div>

                  {/* Incoming ambulance alert */}
                  {hasIncoming && (
                    <div style={{
                      background: '#1c0c00', border: '1px solid #f97316',
                      borderRadius: 6, padding: '5px 8px', marginBottom: 8,
                      fontSize: 11, color: '#fb923c', fontWeight: 600,
                    }}>
                      🚑 INCOMING: {h.incomingAmbulanceId}<br />
                      ⏱️ ETA: {h.incomingEtaMin} min
                    </div>
                  )}

                  {/* AI Briefing */}
                  {h.aiPatientBriefing && (
                    <div style={{
                      background: '#0a0a1a',
                      border: '1px solid #3b82f6',
                      borderRadius: 6, padding: '5px 8px', marginBottom: 8,
                      fontSize: 10, color: '#93c5fd', lineHeight: 1.6,
                    }}>
                      <div style={{ fontWeight: 700, marginBottom: 3, color: '#60a5fa' }}>
                        🤖 AI Patient Briefing:
                      </div>
                      {h.aiPatientBriefing.substring(0, 200)}
                      {h.aiPatientBriefing.length > 200 ? '...' : ''}
                    </div>
                  )}

                  <strong style={{ color: '#facc15' }}>Specialities:</strong>{' '}
                  {(h.specialities || []).join(', ')}<br />
                  <strong style={{ color: '#facc15' }}>Contact:</strong>{' '}
                  {h.contact}<br />
                  <strong style={{ color: '#facc15' }}>Address:</strong>{' '}
                  <span style={{ color: '#94a3b8', fontSize: 10 }}>{h.address}</span>
                </div>
              </div>
            </Popup>
          </Marker>
        );
      })}
    </>
  );
}
