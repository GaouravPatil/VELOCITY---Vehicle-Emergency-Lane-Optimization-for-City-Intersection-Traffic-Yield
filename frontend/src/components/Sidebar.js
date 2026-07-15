import { useState, useRef, useCallback, useEffect } from 'react';
import { getRoutes, getHeatmap, generateAlert, getEvents, setHospitalReadiness } from '../services/api';

const C = { navy:'#0B1849', green:'#124D1C', gold:'#E4B028', cream:'#EBEDE3', dark:'#0f172a', mid:'#1e293b' };

const neu = {
  raised: '4px 4px 10px rgba(0,0,0,0.4), -3px -3px 8px rgba(255,255,255,0.04)',
  inset:  'inset 3px 3px 8px rgba(0,0,0,0.4), inset -3px -3px 8px rgba(255,255,255,0.03)',
  btn:    '3px 3px 8px rgba(0,0,0,0.5), -2px -2px 6px rgba(255,255,255,0.04)',
};

async function geocodeSearch(q) {
  if (!q || q.length < 2) return [];
  try {
    const r = await fetch(`https://nominatim.openstreetmap.org/search?q=${encodeURIComponent(q)}&format=json&limit=6&countrycodes=in&addressdetails=1&viewbox=73.7,18.4,74.1,18.7&bounded=1`);
    const data = await r.json();
    return data.map(p => ({
      name: p.display_name.split(',').slice(0,3).join(', '),
      lat: parseFloat(p.lat), lng: parseFloat(p.lon),
    }));
  } catch { return []; }
}

function SearchInput({ placeholder, onSelect, icon }) {
  const [q, setQ] = useState('');
  const [results, setResults] = useState([]);
  const [sel, setSel] = useState(false);
  const [open, setOpen] = useState(false);
  const timer = useRef(null);
  const ref = useRef(null);

  const search = v => {
    clearTimeout(timer.current);
    timer.current = setTimeout(async () => {
      const r = await geocodeSearch(v);
      setResults(r); setOpen(r.length > 0);
    }, 350);
  };

  useEffect(() => {
    const h = e => { if (ref.current && !ref.current.contains(e.target)) setOpen(false); };
    document.addEventListener('mousedown', h);
    return () => document.removeEventListener('mousedown', h);
  }, []);

  return (
    <div ref={ref} style={{ position:'relative' }}>
      <div style={{
        display:'flex', alignItems:'center', gap:8,
        background:C.mid, borderRadius:10, padding:'9px 12px',
        border:`1.5px solid ${sel ? C.gold : 'transparent'}`, transition:'border .2s',
      }}>
        <span>{icon}</span>
        <input value={q} onChange={e => { setQ(e.target.value); setSel(false); onSelect(null); search(e.target.value); }}
          onFocus={() => results.length > 0 && setOpen(true)}
          placeholder={placeholder}
          style={{ flex:1, background:'transparent', border:'none', outline:'none', color:C.cream, fontSize:12, fontFamily:'Inter,sans-serif' }} />
      </div>
      {open && (
        <div style={{
          position:'absolute', top:'105%', left:0, right:0,
          background:'#1e293b', borderRadius:10, zIndex:3000,
          boxShadow:'0 12px 32px rgba(0,0,0,0.5)', overflow:'hidden', maxHeight:220, overflowY:'auto',
        }}>
          {results.map((r,i) => (
            <div key={i} onClick={() => { setQ(r.name); setSel(true); onSelect(r); setOpen(false); }}
              style={{ padding:'9px 12px', cursor:'pointer', fontSize:11, color:C.cream, borderBottom:'1px solid #334155' }}
              onMouseEnter={e=>e.currentTarget.style.background='#0f172a'}
              onMouseLeave={e=>e.currentTarget.style.background='transparent'}>
              {r.name}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

const TABS = [
  { key:'routes',    icon:'🗺',  label:'Routes'   },
  { key:'signals',   icon:'🚦',  label:'Signals'  },
  { key:'events',    icon:'⚠️',  label:'Events'   },
  { key:'vehicles',  icon:'🚨',  label:'Vehicles' },
  { key:'hospitals', icon:'🏥',  label:'Hospitals'},
  { key:'heatmap',   icon:'🌡',  label:'Heatmap'  },
];

const ROLES = [
  { key:'citizen',  emoji:'🧍', label:'Citizen'   },
  { key:'driver',   emoji:'🚑', label:'Driver'    },
  { key:'hospital', emoji:'🏥', label:'Hospital'  },
];

const EVENT_COLORS = { PROTEST:'#ef4444', RALLY:'#f97316', VIP_CONVOY:'#a855f7', EXAM:'#3b82f6', FESTIVAL:'#ec4899', ACCIDENT:'#dc2626' };
const EVENT_EMOJI  = { PROTEST:'✊', RALLY:'📢', VIP_CONVOY:'🚗', EXAM:'📝', FESTIVAL:'🎉', ACCIDENT:'⚠️' };
const READY_COLORS = { READY:'#22c55e', PREPARING:'#eab308', BUSY:'#ef4444', DIVERT:'#a855f7' };

export default function Sidebar({ vehicles, signals, connected, routes, activeRoute, alert, events, hospitals,
  heatmapType, onAlert, onRoutesLoaded, onHeatmapLoaded, onActiveRoute, onHospitalsUpdate }) {

  const [start, setStart]       = useState(null);
  const [end,   setEnd]         = useState(null);
  const [loading, setLoading]   = useState(false);
  const [tab, setTab]           = useState('routes');
  const [role, setRole]         = useState('citizen');
  const [hmType, setHmType]     = useState('ALL');

  const overridden = signals.filter(s => s.state === 'OVERRIDDEN_GREEN');

  const fetchRoutes = async () => {
    if (!start || !end) { onAlert('⚠️ Select both locations.'); return; }
    setLoading(true);
    try {
      const res = await getRoutes(start.lat, start.lng, end.lat, end.lng);
      onRoutesLoaded(res.data, start, end);
      const nearby = res.data.nearbyVehicles || [];
      const conflicts = res.data.eventConflicts || [];
      if (conflicts.length > 0) {
        onAlert(`🚫 Route passes through ${conflicts.length} event zone(s): ${conflicts.map(e=>e.name).join(', ')}. Rerouting advised.`);
      } else if (nearby.length > 0) {
        const ar = await generateAlert(nearby, 'SHORTEST');
        onAlert(ar.data.alert);
      } else {
        onAlert('✅ Route clear. No incidents detected.');
      }
    } catch { onAlert('⚠️ Backend connection failed.'); }
    setLoading(false);
  };

  const handleHeatmap = async t => {
    setHmType(t);
    try { const r = await getHeatmap(t); onHeatmapLoaded(r.data, t); } catch {}
  };

  const handleReadiness = async (id, status) => {
    try {
      await setHospitalReadiness(id, status);
      const updated = hospitals.map(h => h.id === id ? {...h, readinessStatus: status} : h);
      onHospitalsUpdate(updated);
    } catch {}
  };

  const S = { // shared styles
    section: { display:'flex', flexDirection:'column', gap:10 },
    label:   { fontSize:9, fontWeight:700, color:C.gold, letterSpacing:'0.14em', textTransform:'uppercase' },
    card:    { background:C.mid, borderRadius:10, padding:12, boxShadow:neu.raised },
  };

  return (
    <div style={{
      width:340, background:C.dark, height:'100vh', display:'flex', flexDirection:'column',
      borderRight:`1px solid ${C.mid}`, fontFamily:'Inter,sans-serif',
    }}>
      {/* Header */}
      <div style={{ background:'#111827', padding:'16px 16px 12px', borderBottom:`2px solid ${C.gold}` }}>
        <div style={{ display:'flex', alignItems:'center', gap:10, marginBottom:8 }}>
          <div style={{ width:42, height:42, borderRadius:10, background:C.navy, display:'flex', alignItems:'center', justifyContent:'center', fontSize:22 }}>🚨</div>
          <div>
            <div style={{ fontSize:16, fontWeight:800, color:C.cream, letterSpacing:'-0.02em' }}>Emergency Corridor</div>
            <div style={{ fontSize:9, color:C.gold, fontWeight:700, letterSpacing:'0.15em' }}>PUNE · AI-POWERED</div>
          </div>
          <div style={{ marginLeft:'auto', fontSize:10, color:connected?'#22c55e':'#f87171', fontWeight:600, display:'flex', alignItems:'center', gap:4 }}>
            <span style={{ width:7, height:7, borderRadius:'50%', background:connected?'#22c55e':'#f87171', display:'inline-block', animation:connected?'pulseDot 2s infinite':'none' }}/>
            {connected?'LIVE':'OFF'}
          </div>
        </div>

        {/* Role switcher */}
        <div style={{ display:'flex', gap:4, background:C.mid, borderRadius:8, padding:3 }}>
          {ROLES.map(r => (
            <button key={r.key} onClick={() => setRole(r.key)} style={{
              flex:1, padding:'5px 0', borderRadius:6, border:'none', cursor:'pointer',
              background: role===r.key ? C.gold : 'transparent',
              color: role===r.key ? C.navy : '#64748b',
              fontSize:10, fontWeight:700, transition:'all .2s',
            }}>{r.emoji} {r.label}</button>
          ))}
        </div>
      </div>

      {/* Alert banner */}
      {alert && (
        <div style={{
          margin:'10px 12px 0', padding:10, borderRadius:10, fontSize:11, lineHeight:1.6,
          background: alert.startsWith('✅') ? '#052e16' : '#1c0a00',
          border:`1px solid ${alert.startsWith('✅')?'#22c55e':'#f97316'}`,
          color:C.cream,
        }}>{alert}</div>
      )}

      {/* Tab Bar */}
      <div style={{ padding:'10px 12px 0', display:'flex', flexWrap:'wrap', gap:4 }}>
        {TABS.map(t => (
          <button key={t.key} onClick={() => setTab(t.key)} style={{
            padding:'5px 8px', borderRadius:7, border:'none', cursor:'pointer',
            background: tab===t.key ? C.gold : C.mid,
            color: tab===t.key ? C.navy : '#64748b',
            fontSize:10, fontWeight:700, transition:'all .2s',
          }}>{t.icon} {t.label}</button>
        ))}
      </div>

      {/* Content */}
      <div style={{ flex:1, overflowY:'auto', padding:12, display:'flex', flexDirection:'column', gap:12 }}>

        {/* ── Routes ── */}
        {tab === 'routes' && (
          <div style={S.section}>
            <div style={S.label}>Search Pune Locations</div>
            <SearchInput placeholder="Start location in Pune..." onSelect={setStart} icon="📍" />
            <SearchInput placeholder="Destination in Pune..."    onSelect={setEnd}   icon="🏁" />
            <button onClick={fetchRoutes} disabled={loading} style={{
              padding:'12px 0', borderRadius:10, border:'none', cursor:loading?'default':'pointer',
              background:loading?C.mid:C.gold, color:loading?'#64748b':C.navy,
              fontWeight:800, fontSize:13, transition:'all .2s',
            }}>{loading ? '⏳ Fetching...' : '🔍 Find Routes'}</button>

            {routes.length > 0 && (
              <>
                <div style={S.label}>Select Route</div>
                {routes.map((r,i) => (
                  <div key={i} onClick={() => onActiveRoute(i)} style={{
                    ...S.card, cursor:'pointer',
                    borderLeft:`4px solid ${r.color}`,
                    background: activeRoute===i ? '#1a2744' : C.mid,
                    transform: activeRoute===i ? 'scale(0.98)' : 'scale(1)',
                  }}>
                    <div style={{ fontWeight:700, fontSize:12, color:C.cream, display:'flex', gap:8, alignItems:'center' }}>
                      <span style={{ width:10, height:10, borderRadius:'50%', background:r.color, boxShadow:`0 0 8px ${r.color}`, display:'inline-block' }}/>
                      {r.label}
                    </div>
                    <div style={{ fontSize:11, color:'#94a3b8', marginTop:4 }}>
                      {r.distance?.toFixed(1)} km · {r.duration?.toFixed(0)} min
                    </div>
                    {r.emergencyWarning?.hasWarning && (
                      <div style={{ fontSize:10, color:C.gold, marginTop:4, fontWeight:700 }}>
                        ⚠️ {r.emergencyWarning.vehicles?.length} emergency vehicle(s) on corridor
                      </div>
                    )}
                  </div>
                ))}
              </>
            )}
          </div>
        )}

        {/* ── Signals ── */}
        {tab === 'signals' && (
          <div style={S.section}>
            <div style={S.label}>Smart Signal Status — Pune ({signals.length} junctions)</div>
            {overridden.length > 0 && (
              <div style={{ background:'#003320', border:'1px solid #00ff88', borderRadius:10, padding:10, fontSize:11, color:'#00ff88', fontWeight:700 }}>
                🚨 {overridden.length} signal(s) OVERRIDDEN for emergency vehicles
              </div>
            )}
            {signals.map(s => (
              <div key={s.id} style={{ ...S.card, borderLeft:`3px solid ${s.state==='OVERRIDDEN_GREEN'?'#00ff88':s.state==='GREEN'?'#22c55e':s.state==='YELLOW'?'#eab308':'#ef4444'}` }}>
                <div style={{ display:'flex', justifyContent:'space-between', alignItems:'center' }}>
                  <span style={{ fontSize:11, fontWeight:700, color:C.cream }}>{s.location}</span>
                  <span style={{
                    fontSize:9, fontWeight:800, padding:'2px 6px', borderRadius:5,
                    background: s.state==='OVERRIDDEN_GREEN'?'#003320':s.state==='GREEN'?'#052e16':s.state==='YELLOW'?'#1c1404':'#1c0404',
                    color: s.state==='OVERRIDDEN_GREEN'?'#00ff88':s.state==='GREEN'?'#22c55e':s.state==='YELLOW'?'#eab308':'#ef4444',
                  }}>{s.state==='OVERRIDDEN_GREEN'?'🚨 OVERRIDE':s.state}</span>
                </div>
                <div style={{ fontSize:10, color:'#64748b', marginTop:4 }}>
                  ⏱ {s.currentTimerSec}s · {s.state==='OVERRIDDEN_GREEN'?`By ${s.overriddenBy}`:`Cycle: ${s.normalCycleSec}s`}
                  {s.cctvDetected && <span style={{ color:'#00ff88', marginLeft:8 }}>📷 {(s.detectionConfidence*100).toFixed(0)}%</span>}
                </div>
              </div>
            ))}
            {signals.length === 0 && <div style={{ color:'#64748b', fontSize:12, textAlign:'center', paddingTop:20 }}>Connecting to signal network...</div>}
          </div>
        )}

        {/* ── Events ── */}
        {tab === 'events' && (
          <div style={S.section}>
            <div style={S.label}>Active Events in Pune ({events.length})</div>
            {events.map(e => (
              <div key={e.id} style={{ ...S.card, borderLeft:`3px solid ${EVENT_COLORS[e.type]||'#f97316'}` }}>
                <div style={{ display:'flex', justifyContent:'space-between', alignItems:'center' }}>
                  <span style={{ fontSize:11, fontWeight:700, color:C.cream }}>
                    {EVENT_EMOJI[e.type]} {e.name}
                  </span>
                  <span style={{
                    fontSize:9, fontWeight:800, padding:'2px 6px', borderRadius:5,
                    background:`${EVENT_COLORS[e.type]}22`, color:EVENT_COLORS[e.type],
                  }}>{e.severity}</span>
                </div>
                <div style={{ fontSize:10, color:'#94a3b8', marginTop:4, lineHeight:1.6 }}>
                  📍 {e.location} · 📏 {e.radiusKm}km · 🕐 Clears {e.expectedClearTime}
                </div>
                <div style={{ fontSize:10, color:'#64748b', marginTop:3 }}>{e.description}</div>
                <div style={{ marginTop:6, fontSize:10, color:'#f87171', fontWeight:600 }}>🚑 Ambulance rerouting active</div>
              </div>
            ))}
            {events.length === 0 && <div style={{ color:'#64748b', fontSize:12, textAlign:'center', paddingTop:20 }}>No active events</div>}
          </div>
        )}

        {/* ── Vehicles ── */}
        {tab === 'vehicles' && (
          <div style={S.section}>
            <div style={S.label}>Live Vehicles — Pune ({vehicles.length})</div>
            {vehicles.map(v => {
              const vc = { AMBULANCE:'#ef4444', FIRE:'#f97316', POLICE:'#3b82f6' };
              const ve = { AMBULANCE:'🚑', FIRE:'🚒', POLICE:'🚓' };
              return (
                <div key={v.id} style={{ ...S.card, borderLeft:`3px solid ${vc[v.type]||C.gold}` }}>
                  <div style={{ fontWeight:700, fontSize:12, color:C.cream }}>{ve[v.type]} {v.id}</div>
                  <div style={{ fontSize:10, color:'#94a3b8', marginTop:4, lineHeight:1.7 }}>
                    <span style={{color:'#22c55e'}}>Speed:</span> {Math.round(v.speed)} km/h ·{' '}
                    <span style={{color:C.gold}}>{v.status}</span><br/>
                    → {v.destination}<br/>
                    Bearing: {Math.round(v.heading)}°
                  </div>
                </div>
              );
            })}
            {vehicles.length === 0 && <div style={{ color:'#64748b', fontSize:12, textAlign:'center', paddingTop:20 }}>No active vehicles</div>}
          </div>
        )}

        {/* ── Hospitals ── */}
        {tab === 'hospitals' && (
          <div style={S.section}>
            <div style={S.label}>Pune Hospitals ({hospitals.length})</div>
            {hospitals.map(h => {
              const rc = READY_COLORS[h.readinessStatus] || '#22c55e';
              return (
                <div key={h.id} style={{ ...S.card, borderLeft:`3px solid ${rc}` }}>
                  <div style={{ display:'flex', justifyContent:'space-between', alignItems:'center' }}>
                    <span style={{ fontSize:11, fontWeight:700, color:C.cream }}>🏥 {h.name}</span>
                    <span style={{ fontSize:9, fontWeight:800, padding:'2px 6px', borderRadius:5, background:`${rc}22`, color:rc }}>
                      {h.readinessStatus}
                    </span>
                  </div>
                  <div style={{ fontSize:10, color:'#94a3b8', marginTop:4, lineHeight:1.7 }}>
                    🛏 {h.availableBeds}/{h.totalBeds} beds · 📞 {h.contact}
                  </div>
                  {h.incomingAmbulanceId && (
                    <div style={{ marginTop:6, background:'#1c0b00', border:'1px solid #f97316', borderRadius:6, padding:'4px 8px', fontSize:10, color:'#fb923c', fontWeight:600 }}>
                      🚑 INCOMING: {h.incomingAmbulanceId} · ETA {h.incomingEtaMin} min
                    </div>
                  )}
                  {h.aiPatientBriefing && (
                    <div style={{ marginTop:6, background:'#0a0a1a', border:'1px solid #3b82f6', borderRadius:6, padding:'5px 8px', fontSize:10, color:'#93c5fd', lineHeight:1.5 }}>
                      🤖 {h.aiPatientBriefing.substring(0,160)}...
                    </div>
                  )}
                  {/* Readiness controls */}
                  <div style={{ display:'flex', gap:4, marginTop:8 }}>
                    {['READY','PREPARING','BUSY','DIVERT'].map(s => (
                      <button key={s} onClick={() => handleReadiness(h.id, s)} style={{
                        flex:1, padding:'4px 2px', borderRadius:5, border:'none', cursor:'pointer',
                        background: h.readinessStatus===s ? READY_COLORS[s] : C.mid,
                        color: h.readinessStatus===s ? '#000' : '#64748b',
                        fontSize:8, fontWeight:700, transition:'all .2s',
                      }}>{s}</button>
                    ))}
                  </div>
                </div>
              );
            })}
          </div>
        )}

        {/* ── Heatmap ── */}
        {tab === 'heatmap' && (
          <div style={S.section}>
            <div style={S.label}>Heatmap Layer</div>
            {[
              { t:'ALL',      l:'🌐 All Layers',     d:'Crowd + Vehicles + Incidents' },
              { t:'CROWD',    l:'👥 Crowd Density',   d:'People gathering hotspots'    },
              { t:'VEHICLE',  l:'🚨 Vehicle Density', d:'Emergency vehicle trails'     },
              { t:'INCIDENT', l:'🔥 Incident Zones',  d:'Active incident locations'    },
            ].map(({ t, l, d }) => (
              <div key={t} onClick={() => handleHeatmap(t)} style={{
                ...S.card, cursor:'pointer',
                background: hmType===t ? C.navy : C.mid,
                transform: hmType===t ? 'scale(0.98)' : 'scale(1)', transition:'all .2s',
              }}>
                <div style={{ fontWeight:700, fontSize:12, color:C.cream }}>{l}</div>
                <div style={{ fontSize:10, color:'#94a3b8', marginTop:3 }}>{d}</div>
              </div>
            ))}
            <div style={{ fontSize:10, color:'#64748b', lineHeight:1.7 }}>
              🔴 High · 🟡 Medium · 🔵 Low — refreshes every 4s
            </div>
          </div>
        )}
      </div>

      {/* Footer legend */}
      <div style={{ background:C.gold, padding:12, borderTop:`2px solid ${C.green}` }}>
        <div style={{ fontSize:9, fontWeight:800, color:C.navy, letterSpacing:'0.12em', textTransform:'uppercase', marginBottom:6 }}>Route Legend</div>
        <div style={{ fontSize:10, color:C.navy, lineHeight:1.9, fontWeight:500 }}>
          🔵 Shortest · 🟢 Least Traffic · 🟠 Emergency Safe (dashed)<br/>
          🚦 Green glow = Signal Overridden · ⚠️ Zone = Avoid Area
        </div>
      </div>
    </div>
  );
}
