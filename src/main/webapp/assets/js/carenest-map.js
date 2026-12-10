/**
 * Shared OpenStreetMap + Leaflet helpers for CareNest location display,
 * EVV check-in radius visualization, and interactive pickup pin selection.
 */
(function (window) {
    'use strict';

    function isValidLatLng(lat, lng) {
        return Number.isFinite(lat) && Number.isFinite(lng)
            && lat >= -90 && lat <= 90 && lng >= -180 && lng <= 180
            && (Math.abs(lat) > 1e-6 || Math.abs(lng) > 1e-6);
    }

    function distanceMeters(lat1, lng1, lat2, lng2) {
        const toRad = d => (d * Math.PI) / 180;
        const dLat = toRad(lat2 - lat1);
        const dLng = toRad(lng2 - lng1);
        const a = Math.sin(dLat / 2) ** 2
            + Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2;
        return 6371000 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    function googleMapsUrl(lat, lng) {
        return 'https://www.google.com/maps?q=' + encodeURIComponent(lat + ',' + lng);
    }

    function escapeHtml(str) {
        return String(str == null ? '' : str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;');
    }

    function createMap(containerId, lat, lng, zoom) {
        if (typeof L === 'undefined') {
            return null;
        }
        const el = document.getElementById(containerId);
        if (!el) {
            return null;
        }
        const map = L.map(el, { scrollWheelZoom: true }).setView([lat, lng], zoom || 15);
        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
            maxZoom: 19,
            attribution: '&copy; OpenStreetMap'
        }).addTo(map);
        return map;
    }

    function createPinIcon(bgColor, iconClass) {
        return L.divIcon({
            className: '',
            html: '<div class="carenest-pin-badge" style="background:' + bgColor + ';">'
                + '<i class="' + iconClass + '"></i></div>',
            iconSize: [30, 30],
            iconAnchor: [15, 15],
            popupAnchor: [0, -14]
        });
    }

    function acquireBrowserGps(onSuccess, onError, options) {
        if (!navigator.geolocation) {
            if (onError) onError({ message: 'Trình duyệt không hỗ trợ GPS' });
            return;
        }
        const opts = options || { enableHighAccuracy: true, timeout: 8000, maximumAge: 15000 };
        navigator.geolocation.getCurrentPosition(
            onSuccess,
            err => {
                // Retry once without high-accuracy flag if Wi-Fi/laptop geolocation timed out.
                if (opts.enableHighAccuracy && err && err.code !== 1) {
                    navigator.geolocation.getCurrentPosition(
                        onSuccess,
                        onError,
                        { enableHighAccuracy: false, timeout: 6000, maximumAge: 30000 }
                    );
                    return;
                }
                if (onError) onError(err);
            },
            opts
        );
    }

    async function reverseGeocode(lat, lng, targetElement) {
        if (!targetElement || !isValidLatLng(lat, lng)) {
            return;
        }
        try {
            const url = 'https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat='
                + encodeURIComponent(lat) + '&lon=' + encodeURIComponent(lng) + '&accept-language=vi';
            const resp = await fetch(url, { headers: { Accept: 'application/json' } });
            if (!resp.ok) return;
            const data = await resp.json();
            if (data && data.display_name) {
                targetElement.textContent = data.display_name;
            }
        } catch (ignored) {
            // Keep raw coordinate display if reverse geocoding is offline or rate-limited.
        }
    }

    window.CareNestMap = {
        isValidLatLng: isValidLatLng,
        distanceMeters: distanceMeters,
        googleMapsUrl: googleMapsUrl,
        escapeHtml: escapeHtml,
        createMap: createMap,
        createPinIcon: createPinIcon,
        acquireBrowserGps: acquireBrowserGps,
        reverseGeocode: reverseGeocode
    };
})(window);
