import axios from 'axios';

const BASE = 'http://localhost:8081/api';

// ── Core ─────────────────────────────────────────────────────────────
export const getVehicles  = ()                              => axios.get(`${BASE}/vehicles`);
export const getHeatmap   = (type = 'ALL')                  => axios.get(`${BASE}/heatmap?type=${type}`);
export const getRoutes    = (sLat, sLng, eLat, eLng)        =>
  axios.post(`${BASE}/routes`, { startLat: sLat, startLng: sLng, endLat: eLat, endLng: eLng });
export const generateAlert = (vehicles, routeType)           =>
  axios.post(`${BASE}/alert`, { vehicles, routeType });

// ── Smart Signals ─────────────────────────────────────────────────────
export const getSignals   = ()                              => axios.get(`${BASE}/signals`);

// ── Event Zones ───────────────────────────────────────────────────────
export const getEvents    = ()                              => axios.get(`${BASE}/events`);
export const checkRouteEvents = (sLat, sLng, eLat, eLng)   =>
  axios.post(`${BASE}/events/check-route`, { startLat: sLat, startLng: sLng, endLat: eLat, endLng: eLng });

// ── Hospitals ─────────────────────────────────────────────────────────
export const getHospitals = ()                              => axios.get(`${BASE}/hospitals`);
export const setHospitalReadiness = (id, status)            =>
  axios.post(`${BASE}/hospitals/${id}/readiness`, { status });

// ── Traffic Scatter ───────────────────────────────────────────────────
export const getScatterPlan = ()                            => axios.get(`${BASE}/scatter`);
