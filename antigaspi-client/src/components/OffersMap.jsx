import { useEffect, useRef } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { CENTER } from '../lib/format.js';

export default function OffersMap({ offers, position, selectedId, onSelect }) {
  const el = useRef(null);
  const map = useRef(null);
  const layer = useRef(null);
  const onSelectRef = useRef(onSelect);
  onSelectRef.current = onSelect;
  /*Les « refs » : des boîtes qui gardent leur contenu*/

  useEffect(() => {
    map.current = L.map(el.current, { scrollWheelZoom: false }).setView([CENTER.lat, CENTER.lng], 13);
    /*créer la carte (une seule fois)*/
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '© <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
    }).addTo(map.current);
    layer.current = L.layerGroup().addTo(map.current);
    return () => {
      map.current.remove();
      map.current = null;
    };
  }, []);

  useEffect(() => {
    layer.current.clearLayers();
    const points = [];
    const perShop = {};
    offers.forEach((o) => {
      const n = (perShop[o.commerce.id] = (perShop[o.commerce.id] ?? -1) + 1);
      const lat = o.commerce.lat + n * 0.0006;
      const icon = L.divIcon({
        className: '',
        html: `<span class="pin${o.id === selectedId ? ' is-selected' : ''}">${o.prixReduit} DT</span>`,
        iconSize: [56, 28],
        iconAnchor: [28, 28],
      });
      const m = L.marker([lat, o.commerce.lng], { icon, title: `${o.commerce.nom} : ${o.titre}`, keyboard: true });
      m.on('click', () => onSelectRef.current(o.id));
      m.addTo(layer.current);
      points.push([lat, o.commerce.lng]);
    });
    if (position) {
      L.circleMarker([position.lat, position.lng], { radius: 8, color: '#10302a', fillColor: '#ffd43b', fillOpacity: 1, weight: 3 })
        .bindTooltip('Vous êtes ici')
        .addTo(layer.current);
      points.push([position.lat, position.lng]);
    }
    if (points.length) map.current.fitBounds(points, { padding: [40, 40], maxZoom: 15 });
  }, [offers, position, selectedId]);

  return <div ref={el} className="map" role="region" aria-label="Carte des offres" />;
}
