import { useEffect, useRef, useState } from 'react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

export default function useWebSocket() {
  const [vehicles, setVehicles]   = useState([]);
  const [signals,  setSignals]    = useState([]);
  const [connected, setConnected] = useState(false);
  const clientRef = useRef(null);

  useEffect(() => {
    const client = new Client({
      webSocketFactory: () => new SockJS('http://localhost:8081/ws'),
      reconnectDelay: 3000,
      onConnect: () => {
        setConnected(true);

        // Live vehicle positions
        client.subscribe('/topic/vehicles', (msg) => {
          try { setVehicles(JSON.parse(msg.body)); } catch (e) {}
        });

        // Smart signal states (green override, timer, CCTV)
        client.subscribe('/topic/signals', (msg) => {
          try { setSignals(JSON.parse(msg.body)); } catch (e) {}
        });
      },
      onDisconnect:  () => setConnected(false),
      onStompError:  () => setConnected(false),
    });

    client.activate();
    clientRef.current = client;
    return () => client.deactivate();
  }, []);

  return { vehicles, signals, connected };
}
