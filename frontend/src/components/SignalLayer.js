import { Marker, Popup } from 'react-leaflet';
import L from 'leaflet';

const STATE_CONFIG = {
  GREEN:            { color: '#22c55e', glow: '#22c55e', label: 'GREEN',          bg: '#052e16' },
  RED:              { color: '#ef4444', glow: '#ef4444', label: 'RED',            bg: '#1c0404' },
  YELLOW:           { color: '#eab308', glow: '#eab308', label: 'YELLOW',         bg: '#1c1404' },
  OVERRIDDEN_GREEN: { color: '#00ff88', glow: '#00ff88', label: '🚨 OVERRIDE',    bg: '#003320' },
};

function createSignalIcon(signal) {
  const cfg = STATE_CONFIG[signal.state] || STATE_CONFIG.RED;
  const isOverride = signal.state === 'OVERRIDDEN_GREEN';

  return L.divIcon({
    html: `
      <div style="
        width:26px; height:38px;
        display:flex; flex-direction:column;
        align-items:center; justify-content:center; gap:2px;
        background:#1a1a2e;
        border-radius:8px;
        border:2px solid ${cfg.color};
        box-shadow:0 0 ${isOverride ? '14px' : '6px'} ${cfg.glow},
                   0 0 ${isOverride ? '28px' : '12px'} ${cfg.glow}40;
        ${isOverride ? 'animation:signalPulse 0.8s infinite alternate;' : ''}
        padding:3px;
      ">
        <div style="width:12px;height:12px;border-radius:50%;
          background:${signal.state === 'RED' || signal.state === 'OVERRIDDEN_GREEN' ? 'transparent' : '#ef4444'};
          opacity:${signal.state === 'RED' ? 1 : 0.2};
          border:1px solid #ef444460;"></div>
        <div style="width:12px;height:12px;border-radius:50%;
          background:${signal.state === 'YELLOW' ? '#eab308' : 'transparent'};
          opacity:${signal.state === 'YELLOW' ? 1 : 0.2};
          border:1px solid #eab30860;"></div>
        <div style="width:12px;height:12px;border-radius:50%;
          background:${(signal.state === 'GREEN' || signal.state === 'OVERRIDDEN_GREEN') ? cfg.color : 'transparent'};
          opacity:${(signal.state === 'GREEN' || signal.state === 'OVERRIDDEN_GREEN') ? 1 : 0.2};
          border:1px solid ${cfg.color}60;"></div>
      </div>`,
    className: '',
    iconSize:   [26, 38],
    iconAnchor: [13, 38],
  });
}

export default function SignalLayer({ signals }) {
  if (!signals || signals.length === 0) return null;

  return (
    <>
      {signals.map(signal => {
        const cfg = STATE_CONFIG[signal.state] || STATE_CONFIG.RED;
        const isOverride = signal.state === 'OVERRIDDEN_GREEN';

        return (
          <Marker
            key={signal.id}
            position={[signal.lat, signal.lng]}
            icon={createSignalIcon(signal)}
          >
            <Popup>
              <div style={{
                minWidth: 220, fontFamily: 'Inter, sans-serif',
                color: '#e2e8f0', padding: 0,
              }}>
                <div style={{
                  background: isOverride ? '#003320' : '#0f172a',
                  padding: '10px 14px',
                  borderRadius: '10px 10px 0 0',
                  borderBottom: `2px solid ${cfg.color}`,
                  fontWeight: 700, fontSize: 13,
                  display: 'flex', justifyContent: 'space-between', alignItems: 'center',
                }}>
                  <span>🚦 {signal.location}</span>
                  <span style={{
                    background: cfg.color,
                    color: '#000',
                    borderRadius: 6,
                    padding: '2px 8px',
                    fontSize: 10, fontWeight: 800,
                  }}>{cfg.label}</span>
                </div>
                <div style={{
                  background: '#0f172a',
                  padding: '10px 14px',
                  borderRadius: '0 0 10px 10px',
                  fontSize: 11, lineHeight: 1.9,
                }}>
                  {isOverride && (
                    <div style={{
                      background: '#003320', border: '1px solid #00ff88',
                      borderRadius: 6, padding: '5px 8px', marginBottom: 8,
                      fontSize: 11, color: '#00ff88', fontWeight: 700,
                    }}>
                      🚨 OVERRIDDEN BY: {signal.overriddenBy}<br />
                      📷 CCTV Confidence: {(signal.detectionConfidence * 100).toFixed(0)}%
                    </div>
                  )}
                  <strong style={{ color: '#facc15' }}>Timer:</strong>{' '}
                  {signal.currentTimerSec}s remaining<br />
                  <strong style={{ color: '#facc15' }}>Cycle:</strong> {signal.normalCycleSec}s<br />
                  {signal.pausedAtSec > 0 && (
                    <><strong style={{ color: '#facc15' }}>Paused At:</strong> {signal.pausedAtSec}s<br /></>
                  )}
                  <strong style={{ color: '#facc15' }}>Lanes:</strong>{' '}
                  {(signal.lanes || []).join(' · ') || 'N/A'}<br />
                  <strong style={{ color: '#facc15' }}>CCTV:</strong>{' '}
                  <span style={{ color: signal.cctvDetected ? '#22c55e' : '#94a3b8' }}>
                    {signal.cctvDetected ? '🟢 ACTIVE — Vehicle Detected' : '⚪ Monitoring'}
                  </span>
                </div>
              </div>
            </Popup>
          </Marker>
        );
      })}
    </>
  );
}
