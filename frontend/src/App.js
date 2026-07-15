import { useState, useEffect, useCallback, useRef } from 'react';
import { MapContainer, TileLayer, useMap } from 'react-leaflet';
import 'leaflet/dist/leaflet.css';
import L from 'leaflet';
delete L.Icon.Default.prototype._getIconUrl;
L.Icon.Default.mergeOptions({
  iconRetinaUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon-2x.png',
  iconUrl:       'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
  shadowUrl:     'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
});

import useWebSocket      from './hooks/useWebSocket';
import HeatmapLayer      from './components/HeatmapLayer';
import VehicleMarkers    from './components/VehicleMarkers';
import RouteLayer        from './components/RouteLayer';
import SignalLayer       from './components/SignalLayer';
import EventZoneLayer    from './components/EventZoneLayer';
import HospitalMarkers   from './components/HospitalMarkers';
import Sidebar           from './components/Sidebar';
import { getHeatmap, getEvents, getHospitals } from './services/api';

const PUNE_CENTER = [18.5204, 73.8567];

function FlyToBounds({ startPos, endPos }) {
  const map = useMap();
  useEffect(() => {
    if (startPos && endPos) {
      map.flyToBounds(L.latLngBounds([startPos, endPos]), { padding: [60,60], maxZoom:14, duration:1.2 });
    }
  }, [startPos, endPos, map]);
  return null;
}

export default function App() {
  const { vehicles, signals, connected } = useWebSocket();
  const [routes,        setRoutes]        = useState([]);
  const [activeRoute,   setActiveRoute]   = useState(0);
  const [startPos,      setStartPos]      = useState(null);
  const [endPos,        setEndPos]        = useState(null);
  const [heatmapPoints, setHeatmapPoints] = useState([]);
  const [heatmapType,   setHeatmapType]   = useState('ALL');
  const [events,        setEvents]        = useState([]);
  const [hospitals,     setHospitals]     = useState([]);
  const [alert,         setAlert]         = useState('');
  const [routeKey,      setRouteKey]      = useState(0);
  const [showSignals,   setShowSignals]   = useState(true);
  const [showEvents,    setShowEvents]    = useState(true);
  const [showHospitals, setShowHospitals] = useState(true);
  const [showCorridors, setShowCorridors] = useState(true);

  // Breadcrumb trails per vehicle
  const trailsRef = useRef({});
  useEffect(() => {
    vehicles.forEach(v => {
      const t = trailsRef.current[v.id] || [];
      t.push([v.lat, v.lng]);
      if (t.length > 12) t.shift();
      trailsRef.current[v.id] = t;
    });
  }, [vehicles]);

  // Load heatmap
  useEffect(() => { getHeatmap('ALL').then(r => setHeatmapPoints(r.data)).catch(()=>{}); }, []);
  useEffect(() => {
    const id = setInterval(() => {
      getHeatmap(heatmapType).then(r => setHeatmapPoints(r.data)).catch(()=>{});
    }, 4000);
    return () => clearInterval(id);
  }, [heatmapType]);

  // Load static data
  useEffect(() => {
    getEvents().then(r => setEvents(r.data)).catch(()=>{});
    getHospitals().then(r => setHospitals(r.data)).catch(()=>{});
  }, []);

  // Refresh hospitals every 10s for ETA updates
  useEffect(() => {
    const id = setInterval(() => {
      getHospitals().then(r => setHospitals(r.data)).catch(()=>{});
    }, 10000);
    return () => clearInterval(id);
  }, []);

  const handleRoutesLoaded = useCallback((data, s, e) => {
    setRoutes(data.routes || []);
    setStartPos([s.lat, s.lng]);
    setEndPos([e.lat, e.lng]);
    setActiveRoute(0);
    setRouteKey(k => k+1);
  }, []);

  const overrideCount = signals.filter(s => s.state === 'OVERRIDDEN_GREEN').length;

  return (
    <div style={{ display:'flex', height:'100vh', overflow:'hidden', background:'#0f0f1a' }}>
      <Sidebar
        vehicles={vehicles} signals={signals} connected={connected}
        routes={routes} activeRoute={activeRoute} alert={alert}
        events={events} hospitals={hospitals} heatmapType={heatmapType}
        onAlert={setAlert} onRoutesLoaded={handleRoutesLoaded}
        onHeatmapLoaded={(d,t) => { setHeatmapPoints(d); setHeatmapType(t); }}
        onActiveRoute={setActiveRoute}
        onHospitalsUpdate={setHospitals}
      />

      <div style={{ flex:1, position:'relative' }}>
        {/* Top-left stats */}
        <div style={{
          position:'absolute', top:12, left:12, zIndex:1000,
          background:'rgba(11,24,73,0.92)', backdropFilter:'blur(10px)',
          borderRadius:12, padding:'8px 16px', border:'1px solid #E4B02840',
          fontFamily:'Inter,sans-serif', fontSize:11, fontWeight:600,
          color:'#EBEDE3', display:'flex', gap:14, alignItems:'center',
        }}>
          <span style={{color:'#f87171'}}>🚨 {vehicles.length} Active</span>
          <span style={{color:'#94a3b8', width:1, height:14, background:'#ffffff20'}}/>
          <span style={{color:'#00ff88'}}>🚦 {overrideCount} Override{overrideCount!==1?'s':''}</span>
          <span style={{color:'#94a3b8', width:1, height:14, background:'#ffffff20'}}/>
          <span style={{color:'#f97316'}}>⚠️ {events.length} Events</span>
          <span style={{color:'#94a3b8', width:1, height:14, background:'#ffffff20'}}/>
          <span style={{color:'#3b82f6'}}>🏥 {hospitals.length} Hospitals</span>
        </div>

        {/* Top-right layer toggles */}
        <div style={{
          position:'absolute', top:12, right:12, zIndex:1000,
          background:'rgba(11,24,73,0.92)', backdropFilter:'blur(10px)',
          borderRadius:12, padding:'8px 14px', border:'1px solid #E4B02840',
          fontFamily:'Inter,sans-serif', fontSize:11, fontWeight:600,
          color:'#EBEDE3', display:'flex', gap:10, alignItems:'center',
        }}>
          {[
            ['🚦', 'Signals',   showSignals,   setShowSignals],
            ['⚠️', 'Events',    showEvents,    setShowEvents],
            ['🏥', 'Hospitals', showHospitals, setShowHospitals],
            ['⭕', 'Corridors', showCorridors, setShowCorridors],
          ].map(([icon, label, val, set]) => (
            <label key={label} style={{ display:'flex', alignItems:'center', gap:4, cursor:'pointer' }}>
              <input type="checkbox" checked={val} onChange={e=>set(e.target.checked)}
                style={{ accentColor:'#E4B028', width:14, height:14 }} />
              {icon} {label}
            </label>
          ))}
        </div>

        <MapContainer center={PUNE_CENTER} zoom={13}
          style={{ height:'100%', width:'100%' }} zoomControl={true}>
          <TileLayer
            url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
            attribution='&copy; OpenStreetMap'
          />
          <FlyToBounds startPos={startPos} endPos={endPos} />
          <HeatmapLayer points={heatmapPoints} type={heatmapType} />
          <VehicleMarkers vehicles={vehicles} showCorridors={showCorridors} trails={trailsRef.current} />
          <RouteLayer key={routeKey} routes={routes} activeRoute={activeRoute} startPos={startPos} endPos={endPos} />
          {showSignals   && <SignalLayer    signals={signals} />}
          {showEvents    && <EventZoneLayer events={events} />}
          {showHospitals && <HospitalMarkers hospitals={hospitals} />}
        </MapContainer>
      </div>

      <style>{`
        @keyframes vehiclePulse { from{box-shadow:0 0 8px currentColor} to{box-shadow:0 0 22px currentColor} }
        @keyframes signalPulse  { from{opacity:1} to{opacity:0.6} }
        @keyframes hospitalPulse{ from{box-shadow:0 0 8px #eab308} to{box-shadow:0 0 22px #eab308} }
        @keyframes eventBlink   { from{opacity:1} to{opacity:0.7} }
        @keyframes pulseDot     { 0%,100%{opacity:1;transform:scale(1)} 50%{opacity:0.5;transform:scale(1.4)} }
        ::-webkit-scrollbar{width:5px}
        ::-webkit-scrollbar-track{background:#0f0f1a}
        ::-webkit-scrollbar-thumb{background:#124D1C;border-radius:4px}
        .leaflet-popup-content-wrapper{background:#0f172a!important;color:#e2e8f0!important;border-radius:12px!important}
        .leaflet-popup-tip{background:#0f172a!important}
      `}</style>
    </div>
  );
}
