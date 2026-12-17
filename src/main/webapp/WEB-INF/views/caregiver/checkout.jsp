<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
  <%@ include file="/WEB-INF/jspf/leaflet-head.jspf" %>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-5xl w-full mx-auto px-4 py-8 space-y-6">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 class="text-2xl font-extrabold text-slate-900">Xác nhận EVV Check-out &amp; Hoàn tất ca</h1>
        <p class="text-sm text-slate-500">
          Kiểm chứng rời điểm hẹn (GPS &le; ${detail.evvRadiusMeters} m hoặc mã EVV OTP) sau khi đã nộp Báo cáo sau ca và hoàn tất thanh toán.
        </p>
      </div>
      <a href="${pageContext.request.contextPath}/caregiver/shifts"
         class="px-4 py-2 rounded-xl border border-slate-300 bg-white hover:bg-slate-50 text-slate-700 text-sm font-semibold transition inline-flex items-center gap-1.5">
        <i class="fa-solid fa-arrow-left"></i> Quay lại danh sách ca
      </a>
    </div>

    <c:if test="${not empty checkoutError}">
      <div class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800">
        <i class="fa-solid fa-circle-exclamation mr-1.5"></i> <c:out value="${checkoutError}" />
      </div>
    </c:if>

    <c:if test="${detail.completedAlready}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-medium text-emerald-800 flex flex-wrap items-center justify-between gap-3">
        <div>
          <i class="fa-solid fa-circle-check mr-1.5"></i>
          Ca làm việc này đã hoàn tất Check-out
          <c:if test="${not empty detail.checkoutTime}">
            lúc <strong><fmt:formatDate value="${detail.checkoutTime}" pattern="HH:mm dd/MM/yyyy" /></strong>
          </c:if>.
        </div>
        <a href="${pageContext.request.contextPath}/caregiver/shifts?tab=history"
           class="px-4 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold transition">
          Xem lịch sử ca
        </a>
      </div>
    </c:if>

    <c:if test="${!detail.completedAlready && !detail.readyToCheckout}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm font-medium text-amber-900 space-y-1">
        <div>
          <i class="fa-solid fa-lock mr-1.5"></i>
          <strong>Chưa đủ điều kiện mở Check-out:</strong>
        </div>
        <ul class="list-disc pl-5 text-xs space-y-0.5 text-amber-800">
          <c:if test="${!detail.hasReport}">
            <li>Bạn cần nộp <strong>Báo cáo sau ca</strong> trước khi Check-out.</li>
          </c:if>
          <c:if test="${!detail.paid}">
            <li>Đơn chưa ở trạng thái <strong>Đã thanh toán (PAID)</strong> — theo quy định, cần hoàn tất thanh toán trước khi Check-out.</li>
          </c:if>
          <c:if test="${detail.hasReport && detail.paid && !detail.readyStatus}">
            <li>Trạng thái ca hiện tại là <strong>${detail.bookingStatus}</strong> nên chưa sẵn sàng Check-out.</li>
          </c:if>
        </ul>
      </div>
    </c:if>

    <c:if test="${detail.readyToCheckout && detail.tooEarlyToCheckout}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm font-medium text-amber-900 space-y-1">
        <div>
          <i class="fa-regular fa-hourglass-half mr-1.5"></i>
          Thời gian chăm sóc thực tế mới đạt <strong>${detail.elapsedMinutes} phút</strong>
          (ngưỡng tối thiểu để Check-out GPS tự động là <strong>${detail.minShiftMinutes} phút</strong>).
        </div>
        <p class="text-xs text-amber-800">
          Để tránh bấm Check-out nhầm hoặc kết thúc quá sớm một phía, nút <strong>Check-out GPS tự động (&le; ${detail.evvRadiusMeters} m)</strong> đang tạm khóa. Nếu hai bên thống nhất hoàn thành ca ngay, vui lòng nhập <strong>Mã EVV OTP 6 số</strong> trên màn hình Lịch hẹn của khách hàng ở cột bên phải.
        </p>
      </div>
    </c:if>

    <!-- Tóm tắt ca, Báo cáo sau ca & Thanh toán -->
    <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4">
      <div class="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-4">
        <div>
          <div class="flex flex-wrap items-center gap-2">
            <span class="px-2.5 py-1 rounded-full bg-slate-100 text-slate-800 text-xs font-extrabold">#<c:out value="${detail.bookingCode}" /></span>
            <span class="px-2.5 py-1 rounded-full text-xs font-bold ${detail.bookingMode == 'INSTANT' ? 'bg-amber-50 text-amber-700' : 'bg-indigo-50 text-indigo-700'}">
              ${detail.bookingMode == 'INSTANT' ? 'Đặt ngay' : 'Đặt trước'}
            </span>
            <span class="px-2.5 py-1 rounded-full text-xs font-bold ${detail.paid ? 'bg-emerald-100 text-emerald-800' : 'bg-orange-100 text-orange-800'}">
              <i class="fa-solid ${detail.paid ? 'fa-circle-check' : 'fa-clock'} mr-1"></i>
              ${detail.paid ? 'Đã thanh toán' : 'Chưa thanh toán'}
            </span>
            <span class="px-2.5 py-1 rounded-full text-xs font-bold ${detail.hasReport ? 'bg-indigo-100 text-indigo-800' : 'bg-slate-100 text-slate-600'}">
              <i class="fa-solid fa-file-medical mr-1"></i>
              ${detail.hasReport ? 'Đã nộp báo cáo sau ca' : 'Chưa có báo cáo sau ca'}
            </span>
          </div>
          <h2 class="text-lg font-extrabold text-slate-900 mt-2"><c:out value="${detail.serviceName}" /></h2>
          <div class="text-xs text-slate-600 mt-1 flex flex-wrap gap-x-5 gap-y-1">
            <span>
              <i class="fa-regular fa-clock text-brand-600 mr-1"></i>
              Lịch đặt (dự kiến):
              <fmt:formatDate value="${detail.startTime}" pattern="HH:mm dd/MM/yyyy" /> &ndash;
              <fmt:formatDate value="${detail.endTime}" pattern="HH:mm" />
            </span>
            <c:if test="${not empty detail.checkinTime}">
              <span class="text-emerald-700 font-semibold">
                <i class="fa-solid fa-right-to-bracket mr-1"></i>
                Đã Check-in: <fmt:formatDate value="${detail.checkinTime}" pattern="HH:mm dd/MM" />
                <c:if test="${not empty detail.checkinMethodDisplay}">(${detail.checkinMethodDisplay})</c:if>
              </span>
              <span class="text-brand-700 font-bold">
                <i class="fa-solid fa-stopwatch mr-1"></i>
                Thời gian phục vụ: ${detail.elapsedDurationDisplay}
              </span>
            </c:if>
          </div>
        </div>

        <div class="text-right text-xs text-slate-500 space-y-0.5">
          <div>Khách đặt: <strong class="text-slate-800"><c:out value="${detail.customerName}" /></strong></div>
          <div>SĐT liên hệ: <strong class="text-slate-800"><c:out value="${detail.customerPhone}" /></strong></div>
          <c:if test="${detail.estimatedPayout != null}">
            <div class="pt-1 text-teal-700 font-bold">
              Thù lao ca (${100 - detail.commissionPct}%):
              <fmt:formatNumber value="${detail.estimatedPayout}" type="number" maxFractionDigits="0" /> VNĐ
            </div>
          </c:if>
        </div>
      </div>

      <div class="grid sm:grid-cols-2 gap-4 text-sm">
        <div class="rounded-2xl bg-slate-50 border border-slate-200/80 p-4">
          <div class="text-xs font-bold uppercase tracking-wider text-slate-400">Người cao tuổi</div>
          <div class="font-bold text-slate-900 mt-1"><c:out value="${detail.recipientName}" /></div>
          <c:if test="${not empty detail.recipientPhone}">
            <div class="text-xs text-slate-600 mt-0.5">SĐT nhà: <c:out value="${detail.recipientPhone}" /></div>
          </c:if>
        </div>
        <div class="rounded-2xl bg-slate-50 border border-slate-200/80 p-4">
          <div class="text-xs font-bold uppercase tracking-wider text-slate-400">Điểm hẹn EVV Check-out</div>
          <div class="font-semibold text-slate-800 mt-1">
            <i class="fa-solid fa-location-dot text-rose-500 mr-1"></i>
            <c:out value="${detail.pickupAddress}" />
          </div>
          <div class="text-[11px] font-mono text-slate-500 mt-1">
            Tọa độ điểm hẹn: ${detail.pickupLat}, ${detail.pickupLng}
          </div>
        </div>
      </div>

      <c:if test="${detail.hasReport}">
        <div class="rounded-2xl border border-indigo-200/80 bg-indigo-50/60 p-4 text-xs space-y-1.5">
          <div class="flex flex-wrap items-center justify-between gap-2">
            <span class="font-extrabold text-indigo-900">
              <i class="fa-solid fa-clipboard-check mr-1"></i> Báo cáo sau ca đã bàn giao
            </span>
            <c:if test="${detail.reportAbnormalTrend}">
              <span class="px-2 py-0.5 rounded-full bg-rose-100 text-rose-800 font-bold">Có dấu hiệu bất thường</span>
            </c:if>
          </div>
          <c:if test="${not empty detail.reportSummary}">
            <div class="text-slate-800 whitespace-pre-line"><c:out value="${detail.reportSummary}" /></div>
          </c:if>
          <c:if test="${not empty detail.reportIncidents}">
            <div class="text-amber-900"><strong>Sự cố nhỏ:</strong> <c:out value="${detail.reportIncidents}" /></div>
          </c:if>
        </div>
      </c:if>
    </section>

    <c:if test="${detail.readyToCheckout}">
      <div class="grid lg:grid-cols-2 gap-6">
        <!-- Cách 1: Check-out theo GPS thực tế (<= 50m) -->
        <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm flex flex-col justify-between space-y-4">
          <div class="space-y-3">
            <div class="flex items-center justify-between gap-2">
              <h2 class="text-base font-extrabold text-slate-900">
                <i class="fa-solid fa-satellite-dish text-emerald-600 mr-1.5"></i> 1. Check-out theo GPS thực tế
              </h2>
              <button type="button" onclick="refreshGps()"
                      class="px-3 py-1.5 rounded-xl border border-slate-300 hover:bg-slate-50 text-xs font-semibold text-slate-700 transition">
                <i class="fa-solid fa-arrows-rotate mr-1"></i> Lấy lại GPS
              </button>
            </div>

            <div id="gpsStatusBox" class="rounded-2xl border border-slate-200 bg-slate-50 p-4 text-xs text-slate-700 space-y-1.5">
              <div class="font-bold text-slate-800">
                <i class="fa-solid fa-spinner fa-spin mr-1 text-brand-600"></i> Đang lấy tọa độ GPS từ thiết bị...
              </div>
              <p class="text-slate-500">Vui lòng bấm <strong>Cho phép (Allow)</strong> truy cập vị trí trên trình duyệt.</p>
            </div>

            <div class="space-y-1.5">
              <div id="checkoutMap"
                   class="carenest-map-frame w-full h-56 rounded-2xl border border-slate-200 overflow-hidden bg-slate-100"></div>
              <div class="flex flex-wrap items-center justify-between gap-2 text-[11px] text-slate-500">
                <div class="flex flex-wrap items-center gap-3">
                  <span class="inline-flex items-center gap-1"><span class="w-2.5 h-2.5 rounded-full bg-rose-600 inline-block"></span> Điểm hẹn + vòng ${detail.evvRadiusMeters} m</span>
                  <span class="inline-flex items-center gap-1"><span class="w-2.5 h-2.5 rounded-full bg-teal-600 inline-block"></span> Vị trí của bạn</span>
                </div>
                <a id="checkoutGmapsLink" target="_blank" rel="noopener"
                   href="https://www.google.com/maps?q=${detail.pickupLat},${detail.pickupLng}"
                   class="font-semibold text-brand-700 hover:underline">
                  Mở Google Maps <i class="fa-solid fa-arrow-up-right-from-square ml-0.5"></i>
                </a>
              </div>
            </div>
          </div>

          <form id="gpsCheckoutForm" action="${pageContext.request.contextPath}/caregiver/checkout" method="POST" class="space-y-3">
            <input type="hidden" name="bookingId" value="${detail.bookingId}" />
            <input type="hidden" name="mode" value="gps" />
            <input type="hidden" id="gpsLat" name="lat" />
            <input type="hidden" id="gpsLng" name="lng" />

            <c:if test="${detail.tooEarlyToCheckout}">
              <div class="rounded-xl bg-amber-50 border border-amber-200 px-3 py-2 text-[11px] font-semibold text-amber-800">
                <i class="fa-solid fa-lock mr-1"></i> Tạm khóa Check-out GPS tự động vì thời gian chăm sóc mới đạt ${detail.elapsedMinutes} phút (&lt; ${detail.minShiftMinutes} phút).
              </div>
            </c:if>

            <button id="gpsSubmitBtn" type="submit" disabled
                    class="w-full px-5 py-3 rounded-2xl bg-brand-600 hover:bg-brand-700 disabled:bg-slate-300 disabled:cursor-not-allowed text-white text-sm font-bold shadow-sm transition flex items-center justify-center gap-2">
              <i class="fa-solid fa-flag-checkered"></i> Xác nhận Check-out GPS (&le; ${detail.evvRadiusMeters} m)
            </button>
          </form>
        </section>

        <!-- Cách 2: Dự phòng EVV OTP 6 số -->
        <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm flex flex-col justify-between space-y-5">
          <div class="space-y-4">
            <div>
              <h2 class="text-base font-extrabold text-slate-900">
                <i class="fa-solid fa-key text-brand-600 mr-1.5"></i> 2. Xác nhận hoàn tất bằng mã EVV OTP
              </h2>
              <p class="text-xs text-slate-500 mt-1">
                <c:choose>
                  <c:when test="${detail.tooEarlyToCheckout}">
                    Bắt buộc dùng mã EVV OTP 6 số từ khách hàng để xác nhận đồng ý kết thúc ca sớm.
                  </c:when>
                  <c:otherwise>
                    Dùng khi GPS trong nhà bị lệch vượt ${detail.evvRadiusMeters} m hoặc thiết bị chưa mở định vị.
                  </c:otherwise>
                </c:choose>
              </p>
            </div>

            <div class="rounded-2xl bg-slate-50 border border-slate-200/80 p-4 text-xs text-slate-700 space-y-1.5">
              <div class="font-bold text-slate-800">
                <i class="fa-solid fa-circle-info text-brand-600 mr-1"></i> Hướng dẫn đối chiếu nhanh
              </div>
              <p>Khách hàng / Người nhà xem <strong>Mã EVV OTP 6 số</strong> ngay tại mục <em>Lịch sử &amp; Đơn chăm sóc</em> và đọc cho bạn nhập trước khi ra về.</p>
            </div>

            <form action="${pageContext.request.contextPath}/caregiver/checkout" method="POST" class="space-y-3 pt-1">
              <input type="hidden" name="bookingId" value="${detail.bookingId}" />
              <input type="hidden" name="mode" value="otp" />
              <input type="hidden" class="shared-lat" name="lat" />
              <input type="hidden" class="shared-lng" name="lng" />

              <div>
                <label for="evvOtpInput" class="block text-xs font-bold text-slate-700 mb-1">
                  Mã EVV OTP 6 số (từ Lịch hẹn của khách)
                </label>
                <input id="evvOtpInput" type="text" name="evvOtp" inputmode="numeric" maxlength="6" pattern="[0-9]{6}" required
                       placeholder="Nhập 6 chữ số OTP..."
                       ${detail.otpCheckoutReady ? '' : 'disabled'}
                       class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm font-mono tracking-widest focus:ring-2 focus:ring-brand-500 focus:border-brand-500 disabled:bg-slate-100" />
              </div>
              <button type="submit" ${detail.otpCheckoutReady ? '' : 'disabled'}
                      class="w-full px-5 py-3 rounded-2xl bg-emerald-600 hover:bg-emerald-700 disabled:bg-slate-300 disabled:cursor-not-allowed text-white text-sm font-bold transition flex items-center justify-center gap-2">
                <i class="fa-solid fa-shield-check"></i>
                ${detail.tooEarlyToCheckout ? 'Xác nhận kết thúc ca bằng OTP' : 'Check-out bằng mã OTP'}
              </button>
            </form>
          </div>

          <div class="rounded-2xl bg-teal-50/70 border border-teal-200/80 p-3.5 text-xs text-teal-900">
            <i class="fa-solid fa-calendar-check text-teal-600 mr-1"></i>
            Sau khi Check-out thành công, ca làm chuyển sang <strong>Hoàn thành</strong> và lịch của bạn được giải phóng ngay để nhận đơn mới.
          </div>
        </section>
      </div>
    </c:if>
  </main>

  <script>
    const PICKUP_LAT = Number('${detail.pickupLat}');
    const PICKUP_LNG = Number('${detail.pickupLng}');
    const EVV_RADIUS_M = Number('${detail.evvRadiusMeters}');
    const GPS_CHECKOUT_READY = ${detail.gpsCheckoutReady};
    const TOO_EARLY_CHECKOUT = ${detail.tooEarlyToCheckout};
    const MIN_SHIFT_MINUTES = Number('${detail.minShiftMinutes}');

    const evvController = CareNestMap.createEvvController({
      mapId: 'checkoutMap',
      gmapsLinkId: 'checkoutGmapsLink',
      statusBoxId: 'gpsStatusBox',
      submitBtnId: 'gpsSubmitBtn',
      gpsLatId: 'gpsLat',
      gpsLngId: 'gpsLng',
      pickupLat: PICKUP_LAT,
      pickupLng: PICKUP_LNG,
      radiusMeters: EVV_RADIUS_M,
      gpsWindowReady: GPS_CHECKOUT_READY,
      actionLabel: 'Check-out',
      lockedHintHtml: TOO_EARLY_CHECKOUT
        ? 'Vì mới chăm sóc dưới ' + MIN_SHIFT_MINUTES + ' phút, nút Check-out GPS tự động tạm khóa — vui lòng nhập mã EVV OTP 6 số của khách hàng.'
        : '',
      unsupportedHint: 'Hãy sử dụng mã EVV OTP 6 số ở cột bên cạnh.',
      outOfRangeHint: 'Nếu GPS bị lệch hoặc ở trong nhà, hãy nhập <strong>mã EVV OTP 6 số</strong> từ Lịch hẹn của khách hàng.',
      gpsErrorHint: 'Bạn vẫn có thể hoàn tất Check-out bằng mã EVV OTP 6 số ở cột bên cạnh.'
    });

    function refreshGps() {
      evvController.refreshGps();
    }

    document.addEventListener('DOMContentLoaded', () => {
      evvController.initMap();
      refreshGps();
    });
  </script>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
