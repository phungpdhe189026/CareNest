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
        const opts = options || { enableHighAccuracy: true, timeout: 5000, maximumAge: 30000 };
        let settled = false;
        const finishSuccess = pos => {
            if (settled) return;
            settled = true;
            clearTimeout(watchdog);
            if (onSuccess) onSuccess(pos);
        };
        const finishError = err => {
            if (settled) return;
            settled = true;
            clearTimeout(watchdog);
            if (onError) onError(err);
        };
        const watchdog = setTimeout(() => {
            finishError({
                code: 3,
                message: 'Quá thời gian chờ vị trí từ trình duyệt — hãy kiểm tra quyền vị trí trên thanh địa chỉ'
            });
        }, 10500);

        navigator.geolocation.getCurrentPosition(
            finishSuccess,
            err => {
                if (settled) return;
                // Retry once without high-accuracy flag if Wi-Fi/laptop geolocation timed out.
                if (opts.enableHighAccuracy && err && err.code !== 1) {
                    navigator.geolocation.getCurrentPosition(
                        finishSuccess,
                        finishError,
                        { enableHighAccuracy: false, timeout: 4000, maximumAge: 60000 }
                    );
                    return;
                }
                finishError(err);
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

    function createEvvController(opts) {
        let map = null;
        let pin = null;
        let activeRequestSeq = 0;
        const radiusM = Number(opts.radiusMeters || 50);
        const pLat = Number(opts.pickupLat);
        const pLng = Number(opts.pickupLng);
        const actionLabel = opts.actionLabel || 'EVV';

        function setCoords(lat, lng) {
            const latEl = opts.gpsLatId ? document.getElementById(opts.gpsLatId) : null;
            const lngEl = opts.gpsLngId ? document.getElementById(opts.gpsLngId) : null;
            if (latEl) latEl.value = lat;
            if (lngEl) lngEl.value = lng;
            document.querySelectorAll(opts.sharedLatSelector || '.shared-lat').forEach(el => { el.value = lat; });
            document.querySelectorAll(opts.sharedLngSelector || '.shared-lng').forEach(el => { el.value = lng; });
        }

        function updatePin(lat, lng, distM) {
            const link = opts.gmapsLinkId ? document.getElementById(opts.gmapsLinkId) : null;
            if (link) link.href = googleMapsUrl(lat, lng);
            if (!map || typeof L === 'undefined') return;
            try {
                if (!pin) {
                    const cgIcon = createPinIcon('#0D9488', 'fa-solid fa-user-nurse');
                    pin = L.marker([lat, lng], { icon: cgIcon }).addTo(map);
                } else {
                    pin.setLatLng([lat, lng]);
                }
                pin.bindPopup('<strong>Vị trí hiện tại của bạn</strong><br/>Cách điểm hẹn ~' + distM + ' m').openPopup();
                const bounds = L.latLngBounds([[pLat, pLng], [lat, lng]]);
                map.fitBounds(bounds, { padding: [36, 36], maxZoom: 17 });
            } catch (ignored) {
                // Keep GPS verification flowing even if map rendering fails.
            }
        }

        function renderState(html, boxClass, allowSubmit) {
            const box = opts.statusBoxId ? document.getElementById(opts.statusBoxId) : null;
            const btn = opts.submitBtnId ? document.getElementById(opts.submitBtnId) : null;
            if (box) {
                box.className = 'rounded-2xl border p-4 text-xs space-y-1.5 ' + boxClass;
                box.innerHTML = html;
            }
            if (btn) {
                btn.disabled = !(allowSubmit && opts.gpsWindowReady);
            }
        }

        function initMap() {
            if (!isValidLatLng(pLat, pLng) || !opts.mapId) return;
            try {
                map = createMap(opts.mapId, pLat, pLng, 16);
                if (!map) return;
                const pickupIcon = createPinIcon('#E11D48', 'fa-solid fa-house-medical');
                L.marker([pLat, pLng], { icon: pickupIcon })
                    .addTo(map)
                    .bindPopup('<strong>Điểm hẹn chăm sóc</strong><br/>Phạm vi ' + escapeHtml(actionLabel) + ': ' + radiusM + ' m');
                L.circle([pLat, pLng], {
                    radius: radiusM,
                    color: '#0D9488',
                    fillColor: '#14B8A6',
                    fillOpacity: 0.14,
                    weight: 2
                }).addTo(map);
            } catch (ignored) {
                map = null;
            }
        }

        function refreshGps() {
            const seq = ++activeRequestSeq;
            if (!navigator.geolocation) {
                renderState(
                    '<div class="font-bold text-rose-700"><i class="fa-solid fa-circle-xmark mr-1"></i> Trình duyệt không hỗ trợ GPS.</div>'
                    + '<p class="text-slate-600">' + (opts.unsupportedHint || 'Hãy sử dụng mã EVV OTP 6 số ở cột bên cạnh.') + '</p>',
                    'border-rose-200 bg-rose-50 text-rose-800',
                    false
                );
                return;
            }
            renderState(
                '<div class="font-bold text-slate-800"><i class="fa-solid fa-spinner fa-spin mr-1 text-brand-600"></i> Đang xác định vị trí GPS hiện tại...</div>',
                'border-slate-200 bg-slate-50 text-slate-700',
                false
            );
            acquireBrowserGps(
                pos => {
                    if (seq !== activeRequestSeq) return;
                    const lat = pos.coords.latitude;
                    const lng = pos.coords.longitude;
                    const acc = Math.round(pos.coords.accuracy || 0);
                    setCoords(lat.toFixed(7), lng.toFixed(7));

                    const distM = Math.round(distanceMeters(lat, lng, pLat, pLng));
                    updatePin(lat, lng, distM);
                    if (distM <= radiusM) {
                        const lockedHint = !opts.gpsWindowReady && opts.lockedHintHtml
                            ? '<div class="text-amber-800 font-semibold">' + opts.lockedHintHtml + '</div>'
                            : '';
                        renderState(
                            '<div class="font-bold text-emerald-800"><i class="fa-solid fa-circle-check mr-1"></i> Vị trí hợp lệ trong vùng EVV!</div>'
                            + '<div>Tọa độ của bạn: <span class="font-mono">' + lat.toFixed(6) + ', ' + lng.toFixed(6) + '</span> (&plusmn;' + acc + ' m)</div>'
                            + '<div>Khoảng cách tới điểm hẹn: <strong>' + distM + ' m</strong> / ' + radiusM + ' m</div>'
                            + lockedHint,
                            'border-emerald-200 bg-emerald-50 text-emerald-900',
                            true
                        );
                    } else {
                        renderState(
                            '<div class="font-bold text-amber-800"><i class="fa-solid fa-triangle-exclamation mr-1"></i> Ngoài phạm vi EVV (' + distM + ' m &gt; ' + radiusM + ' m)</div>'
                            + '<div>Tọa độ hiện tại: <span class="font-mono">' + lat.toFixed(6) + ', ' + lng.toFixed(6) + '</span> (&plusmn;' + acc + ' m)</div>'
                            + '<p class="text-amber-800">' + (opts.outOfRangeHint || 'Nếu GPS bị lệch hoặc ở trong nhà, hãy nhập <strong>mã EVV OTP 6 số</strong> ở cột bên cạnh.') + '</p>',
                            'border-amber-200 bg-amber-50 text-amber-900',
                            false
                        );
                    }
                },
                err => {
                    if (seq !== activeRequestSeq) return;
                    renderState(
                        '<div class="font-bold text-rose-700"><i class="fa-solid fa-location-crosshairs mr-1"></i> Không lấy được GPS (' + escapeHtml((err && err.message) || 'Từ chối quyền vị trí') + ').</div>'
                        + '<p class="text-slate-600">' + (opts.gpsErrorHint || 'Bạn vẫn có thể thực hiện bằng mã EVV OTP 6 số ở cột bên cạnh.') + '</p>',
                        'border-rose-200 bg-rose-50 text-rose-800',
                        false
                    );
                }
            );
        }

        return { initMap: initMap, refreshGps: refreshGps };
    }

    window.CareNestMap = {
        isValidLatLng: isValidLatLng,
        distanceMeters: distanceMeters,
        googleMapsUrl: googleMapsUrl,
        escapeHtml: escapeHtml,
        createMap: createMap,
        createPinIcon: createPinIcon,
        acquireBrowserGps: acquireBrowserGps,
        reverseGeocode: reverseGeocode,
        createEvvController: createEvvController
    };
})(window);
