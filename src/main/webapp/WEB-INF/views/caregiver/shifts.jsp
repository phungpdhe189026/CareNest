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

  <main class="flex-1 max-w-6xl w-full mx-auto px-4 py-8 space-y-6">
    <c:if test="${param.claimed == '1'}">
      <div id="claimSuccessToast" class="fixed top-20 right-4 z-50 max-w-md rounded-2xl bg-emerald-600 text-white px-4 py-3 text-sm font-semibold flex items-center justify-between gap-3 shadow-xl">
        <span><i class="fa-solid fa-circle-check mr-1.5"></i> Đã nhận đơn thành công! Ca làm việc đã được thêm vào danh sách của bạn.</span>
        <button type="button" onclick="this.parentElement.remove()" class="text-white/80 hover:text-white text-base font-bold">&times;</button>
      </div>
      <script>
        setTimeout(function () {
          var t = document.getElementById('claimSuccessToast');
          if (t) t.remove();
        }, 4500);
      </script>
    </c:if>
    <c:if test="${not empty param.acceptError}">
      <div id="acceptErrorToast" class="fixed top-20 right-4 z-50 max-w-md rounded-2xl bg-rose-600 text-white px-4 py-3 text-sm font-semibold flex items-center justify-between gap-3 shadow-xl">
        <span><i class="fa-solid fa-circle-exclamation mr-1.5"></i>
          <c:choose>
            <c:when test="${param.acceptError == 'overlap'}">Không thể nhận đơn: Bạn đã có ca làm việc trùng khung giờ này.</c:when>
            <c:when test="${param.acceptError == 'taken'}">Đơn này đã được Caregiver khác nhận trước.</c:when>
            <c:when test="${param.acceptError == 'suspended'}">Tài khoản của bạn đang bị đình chỉ nhận đơn mới.</c:when>
            <c:when test="${param.acceptError == 'busy'}">Bạn đang trong ca chưa Check-out nên không thể nhận thêm đơn.</c:when>
            <c:otherwise>Không thể nhận đơn này (<c:out value="${param.acceptError}"/>).</c:otherwise>
          </c:choose>
        </span>
        <button type="button" onclick="this.parentElement.remove()" class="text-white/80 hover:text-white text-base font-bold">&times;</button>
      </div>
      <script>
        setTimeout(function () {
          var t = document.getElementById('acceptErrorToast');
          if (t) t.remove();
        }, 5500);
      </script>
    </c:if>
    <!-- Tab 1: Ca được phân công -->
    <div id="tab-assigned" class="shift-panel space-y-6">
    <div id="assignedOnlySection" class="space-y-6">
    <c:if test="${isSuspended}">
      <div class="rounded-3xl bg-rose-50 border-2 border-rose-300 p-5 shadow-sm flex flex-col sm:flex-row sm:items-start gap-3">
        <div class="w-10 h-10 rounded-2xl bg-rose-600 text-white flex items-center justify-center shrink-0">
          <i class="fa-solid fa-ban text-lg"></i>
        </div>
        <div class="space-y-1 text-sm text-rose-900">
          <div class="font-extrabold text-base">
            Tài khoản đang bị tạm đình chỉ nhận ca mới đến <span class="underline"><c:out value="${suspendedUntilStr}" /></span>
          </div>
          <p class="text-xs text-rose-800">
            Số lần vi phạm hiệu lực hiện tại: <strong>${violationCount} lần</strong>
            <c:if test="${not empty latestViolationTypeLabel}"> &bull; Vi phạm gần nhất: <strong><c:out value="${latestViolationTypeLabel}" /></strong></c:if>
          </p>
          <c:if test="${not empty latestViolationReason}">
            <p class="text-xs text-rose-800">
              <strong>Lý do:</strong> <c:out value="${latestViolationReason}" />
            </p>
          </c:if>
          <p class="text-xs text-rose-700 pt-0.5">
            Trong thời gian đình chỉ, bạn không thể bật Online hoặc nhận đơn mới trên chợ đơn. Bạn vẫn có thể xem lại ca cũ và hoàn tất báo cáo tồn đọng.
          </p>
        </div>
      </div>
    </c:if>

    <!-- Header & Online/Offline Be-style Toggle -->
    <div class="bg-white rounded-3xl border border-slate-200 p-5 sm:p-6 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-4">
      <div>
        <div class="flex flex-wrap items-center gap-2.5">
          <h1 class="text-2xl font-extrabold text-slate-900">Trạm Điều phối &amp; Ca làm việc</h1>
          <c:if test="${not empty contractType}">
            <span class="px-3 py-1 rounded-full text-xs font-bold ${canViewHealthProfile ? 'bg-sky-50 text-sky-700 border border-sky-200' : 'bg-amber-50 text-amber-800 border border-amber-200'}">
              <i class="fa-solid ${canViewHealthProfile ? 'fa-id-card-clip' : 'fa-user-tag'} mr-1"></i>
              ${canViewHealthProfile ? 'Hợp đồng lao động (Xem được bệnh án)' : 'Hợp đồng cộng tác viên (Không xem bệnh án)'}
            </span>
          </c:if>
        </div>
        <p class="text-sm text-slate-500 mt-0.5">
          Bật <strong>Online</strong> để nhận quét đơn Đặt ngay. Sau Check-out mới quay lại danh sách rảnh nhận đơn mới.
        </p>
        <c:if test="${isBusyWithShift}">
          <div class="mt-2 inline-flex items-center gap-2 px-3 py-1 rounded-full bg-amber-100 text-amber-800 text-xs font-bold">
            <i class="fa-solid fa-person-running"></i> Bạn đang trong ca chưa Check-out — tạm ngưng quét đơn Đặt ngay mới
          </div>
        </c:if>
        <c:if test="${!isSuspended && violationCount > 0}">
          <div class="mt-2 inline-flex items-center gap-2 px-3 py-1 rounded-full bg-amber-50 border border-amber-200 text-amber-800 text-xs font-bold">
            <i class="fa-solid fa-triangle-exclamation"></i> Cảnh báo: Bạn hiện có ${violationCount} lần vi phạm đang hiệu lực
          </div>
        </c:if>
      </div>

      <div class="flex flex-wrap items-center gap-2.5 shrink-0">
        <c:if test="${isOnline}">
          <form action="${pageContext.request.contextPath}/caregiver/shift" method="POST"
                onsubmit="return submitWithBrowserGps(event, this, true)" class="inline">
            <input type="hidden" name="action" value="update_location" />
            <input type="hidden" name="lat" value="" />
            <input type="hidden" name="lng" value="" />
            <button type="submit"
                    class="px-3.5 py-2.5 rounded-xl bg-sky-50 hover:bg-sky-100 text-sky-800 border border-sky-200 text-xs font-bold transition inline-flex items-center gap-1.5"
                    title="Cập nhật tọa độ GPS hiện tại để ưu tiên nhận đơn gần nhất">
              <i class="fa-solid fa-location-crosshairs"></i> Cập nhật GPS
            </button>
          </form>
        </c:if>

        <c:choose>
          <c:when test="${isSuspended}">
            <span class="px-4 py-2.5 rounded-xl bg-rose-100 text-rose-700 border border-rose-200 text-xs font-extrabold inline-flex items-center gap-1.5"
                  title="Tài khoản đang bị tạm đình chỉ nhận ca mới đến ${suspendedUntilStr}">
              <i class="fa-solid fa-lock"></i> Đã khóa bật Online (Đình chỉ)
            </span>
          </c:when>
          <c:otherwise>
            <form action="${pageContext.request.contextPath}/caregiver/shift" method="POST"
                  onsubmit="return submitWithBrowserGps(event, this, ${!isOnline})"
                  class="flex items-center gap-3 shrink-0">
              <input type="hidden" name="action" value="toggle_online" />
              <input type="hidden" name="online" value="${!isOnline}" />
              <input type="hidden" name="lat" value="" />
              <input type="hidden" name="lng" value="" />
              <span class="px-3.5 py-2 rounded-full text-xs font-extrabold ${isOnline ? 'bg-emerald-100 text-emerald-800' : 'bg-slate-200 text-slate-700'}">
                <i class="fa-solid fa-circle text-[10px] mr-1 ${isOnline ? 'text-emerald-600' : 'text-slate-500'}"></i>
                ${isOnline ? 'Đang Online' : 'Đang Offline'}
              </span>
              <button type="submit"
                      class="px-5 py-2.5 rounded-xl text-white text-sm font-bold shadow-sm transition ${isOnline ? 'bg-slate-700 hover:bg-slate-800' : 'bg-emerald-600 hover:bg-emerald-700'}">
                <i class="fa-solid fa-power-off mr-1.5"></i> ${isOnline ? 'Tắt nhận đơn' : 'Bật Online ngay'}
              </button>
            </form>
          </c:otherwise>
        </c:choose>
      </div>
    </div>

    <!-- Thông báo thao tác (Toast Popup góc dưới bên trái) -->
    <div id="shiftToastContainer" class="fixed bottom-5 right-5 z-50 flex flex-col gap-2 max-w-sm w-[calc(100vw-2.5rem)] pointer-events-none">
    <c:if test="${param.online == '1'}">
      <div class="shift-toast pointer-events-auto shadow-lg rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-medium text-emerald-800">
        <i class="fa-solid fa-circle-check mr-2"></i>Bạn đã bật <strong>Online</strong> — hệ thống đã đưa bạn vào danh sách sẵn sàng nhận đơn Đặt ngay!
      </div>
    </c:if>
    <c:if test="${param.online == '0'}">
      <div class="rounded-2xl bg-slate-100 border border-slate-200 px-4 py-3 text-sm font-medium text-slate-700">
        <i class="fa-solid fa-moon mr-2"></i>Bạn đã chuyển sang <strong>Offline</strong>. Các lịch Đặt trước bạn đã nhận vẫn giữ nguyên.
      </div>
    </c:if>
    <c:if test="${param.accepted == '1' || param.claimed == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-medium text-emerald-800">
        <i class="fa-solid fa-circle-check mr-2"></i>Nhận đơn thành công! Vui lòng chủ động sắp xếp thời gian để Check-in đúng giờ.
      </div>
    </c:if>
    <c:if test="${param.onlineError == 'suspended'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800">
        <i class="fa-solid fa-ban mr-2"></i>Không thể bật Online vì tài khoản đang trong thời gian tạm đình chỉ nhận ca mới!
      </div>
    </c:if>
    <c:if test="${not empty param.acceptError || param.claimError == 'conflict'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800">
        <i class="fa-solid fa-triangle-exclamation mr-2"></i>
        <c:choose>
          <c:when test="${param.acceptError == 'suspended'}">Bạn đang bị tạm đình chỉ nhận ca mới đến ${suspendedUntilStr}, không thể nhận đơn lúc này.</c:when>
          <c:when test="${param.acceptError == 'already_taken'}">Không thể nhận đơn vì đã có điều dưỡng khác nhận lịch này trước đó.</c:when>
          <c:when test="${param.acceptError == 'expired'}">Không thể nhận đơn vì yêu cầu Đặt ngay đã hết thời gian chờ.</c:when>
          <c:when test="${param.acceptError == 'offline'}">Bạn đang ở trạng thái Offline. Hãy bật Online để nhận đơn Đặt ngay.</c:when>
          <c:when test="${param.acceptError == 'busy_in_shift'}">Không thể nhận đơn mới vì bạn đang có một ca khác chưa hoàn tất Check-out.</c:when>
          <c:when test="${param.acceptError == 'schedule_conflict' || param.claimError == 'conflict'}">Không thể nhận đơn vì trùng khung giờ với ca làm khác bạn đã nhận.</c:when>
          <c:when test="${param.acceptError == 'not_eligible'}">Bạn chưa đáp ứng điều kiện hoặc chuyên môn cho dịch vụ của đơn này.</c:when>
          <c:when test="${param.acceptError == 'not_found'}">Không tìm thấy ca làm việc yêu cầu hoặc ca đã bị hủy.</c:when>
          <c:otherwise>Không thể nhận đơn lúc này. Có thể đơn đã có người nhận, bạn đang bận ca khác hoặc trùng lịch.</c:otherwise>
        </c:choose>
      </div>
    </c:if>
    <c:if test="${param.gpsUpdated == '1'}">
      <div class="rounded-2xl bg-sky-50 border border-sky-200 px-4 py-3 text-sm font-medium text-sky-800">
        <i class="fa-solid fa-location-crosshairs mr-2"></i>Đã cập nhật tọa độ GPS hiện tại để ưu tiên ghép các đơn quanh bạn!
      </div>
    </c:if>
    <c:if test="${param.gpsUpdated == '0'}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm font-medium text-amber-800">
        <i class="fa-solid fa-triangle-exclamation mr-2"></i>Trình duyệt chưa cấp quyền vị trí GPS, hệ thống tạm dùng tọa độ đăng ký mặc định của bạn.
      </div>
    </c:if>
    <c:if test="${param.started == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-medium text-emerald-800">
        <i class="fa-solid fa-circle-check mr-2"></i>
        <c:choose>
          <c:when test="${not empty sessionScope.checkinSuccessMsg}">
            <c:out value="${sessionScope.checkinSuccessMsg}" />
            <c:remove var="checkinSuccessMsg" scope="session" />
          </c:when>
          <c:otherwise>Check-in thành công! Ca làm việc đã bắt đầu.</c:otherwise>
        </c:choose>
      </div>
    </c:if>
    <c:if test="${param.started == '0'}">
      <div class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800">
        <i class="fa-solid fa-circle-exclamation mr-2"></i>Không thể Check-in vì bạn đang có một ca khác chưa hoàn tất Check-out.
      </div>
    </c:if>
    <c:if test="${param.cancelled == '1'}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm font-medium text-amber-800">
        <i class="fa-solid fa-ban mr-2"></i>Đã nhả ca thành công — đơn đã được chuyển lại ra hệ thống cho Điều dưỡng khác.
      </div>
    </c:if>
    <c:if test="${param.reported == '1'}">
      <div class="rounded-2xl bg-brand-50 border border-brand-200 px-4 py-3 text-sm font-medium text-brand-800">
        <i class="fa-solid fa-file-medical mr-2"></i>Đã nộp Báo cáo sau ca!
        Khách hàng có thể xem báo cáo ngay. Nút Check-out sẽ mở sau khi đơn được thanh toán.
      </div>
    </c:if>
    <c:if test="${param.reported == '0'}">
      <div class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800">
        <i class="fa-solid fa-triangle-exclamation mr-2"></i>
        <c:choose>
          <c:when test="${not empty sessionScope.shiftActionError}">
            <c:out value="${sessionScope.shiftActionError}" />
            <c:remove var="shiftActionError" scope="session" />
          </c:when>
          <c:otherwise>Không thể nộp Báo cáo sau ca. Vui lòng kiểm tra lại chỉ số hoặc trạng thái ca.</c:otherwise>
        </c:choose>
      </div>
    </c:if>
    <c:if test="${param.checkout == '1'}">
      <div class="shift-toast pointer-events-auto shadow-lg rounded-2xl bg-teal-50 border border-teal-200 px-4 py-3 text-sm font-medium text-teal-800">
        <i class="fa-solid fa-check-double mr-2"></i>
        <c:choose>
          <c:when test="${not empty sessionScope.checkoutSuccessMsg}">
            <c:out value="${sessionScope.checkoutSuccessMsg}" />
            <c:remove var="checkoutSuccessMsg" scope="session" />
          </c:when>
          <c:otherwise>Check-out thành công! Bạn đã quay lại danh sách rảnh để sẵn sàng nhận đơn mới.</c:otherwise>
        </c:choose>
      </div>
    </c:if>
    <c:if test="${param.checkoutError == '1'}">
      <div class="shift-toast pointer-events-auto shadow-lg rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800">
        <i class="fa-solid fa-lock mr-2"></i>Chưa thể Check-out! Cần nộp Báo cáo sau ca và khách hàng phải hoàn tất thanh toán trước khi Check-out.
      </div>
    </c:if>
    </div>

    <c:if test="${not empty caregiverLoc}">
      <section class="bg-white rounded-3xl border border-slate-200 p-5 shadow-sm space-y-3">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div class="space-y-0.5">
            <div class="flex flex-wrap items-center gap-2">
              <h2 class="text-sm font-extrabold text-slate-900">
                <i class="fa-solid fa-map-location-dot text-brand-600 mr-1.5"></i> Vị trí hiện tại của bạn trên bản đồ
              </h2>
              <span class="px-2.5 py-0.5 rounded-full text-[11px] font-bold ${caregiverLoc.liveGps ? 'bg-emerald-100 text-emerald-800' : 'bg-slate-100 text-slate-700'}">
                ${caregiverLoc.liveGps ? 'GPS Trực tiếp' : 'Địa chỉ mặc định'}
              </span>
            </div>
            <p class="text-xs text-slate-600">
              <span id="caregiverMapAddress">
                <c:out value="${not empty caregiverLoc.baseAddress ? caregiverLoc.baseAddress : 'Đang xác định địa chỉ...'}" />
              </span>
              <span class="font-mono text-[11px] text-slate-400 ml-1">
                (${caregiverLoc.effectiveLat}, ${caregiverLoc.effectiveLng})
              </span>
              <c:if test="${not empty caregiverLoc.locationUpdatedAt}">
                &bull; Cập nhật: <fmt:formatDate value="${caregiverLoc.locationUpdatedAt}" pattern="HH:mm dd/MM/yyyy" />
              </c:if>
            </p>
          </div>
          <div class="flex items-center gap-2">
            <a id="caregiverGmapsLink" target="_blank" rel="noopener"
               href="https://www.google.com/maps?q=${caregiverLoc.effectiveLat},${caregiverLoc.effectiveLng}"
               class="px-3 py-1.5 rounded-xl border border-slate-200 hover:bg-slate-50 text-xs font-semibold text-slate-700 transition inline-flex items-center gap-1.5">
              <i class="fa-solid fa-arrow-up-right-from-square text-brand-600"></i> Mở Google Maps
            </a>
            <button type="button" onclick="toggleCaregiverMap()" id="toggleMapBtn"
                    class="px-3 py-1.5 rounded-xl border border-slate-200 hover:bg-slate-50 text-xs font-semibold text-slate-700 transition">
              Xem bản đồ
            </button>
          </div>
        </div>

        <div id="caregiverMapPanel" class="hidden space-y-2">
          <div id="caregiverLiveMap"
               class="carenest-map-frame w-full h-60 rounded-2xl border border-slate-200 overflow-hidden bg-slate-100"></div>
          <div class="flex flex-wrap items-center gap-4 text-[11px] text-slate-500">
            <span class="inline-flex items-center gap-1.5">
              <span class="w-2.5 h-2.5 rounded-full bg-teal-600 inline-block"></span> Vị trí của bạn
            </span>
            <span class="inline-flex items-center gap-1.5">
              <span class="w-2.5 h-2.5 rounded-full bg-amber-500 inline-block"></span> Đơn Đặt ngay đang quét
            </span>
            <span class="inline-flex items-center gap-1.5">
              <span class="w-2.5 h-2.5 rounded-full bg-indigo-600 inline-block"></span> Đơn Đặt trước trên chợ
            </span>
          </div>
        </div>

        <div id="mapJobsData" class="hidden">
          <c:forEach var="job" items="${openInstantJobs}">
            <span class="map-job-item" data-kind="INSTANT" data-code="<c:out value='${job.bookingCode}' />"
                  data-service="<c:out value='${job.serviceName}' />" data-dist="${job.distanceKm}"
                  data-lat="${job.pickupLat}" data-lng="${job.pickupLng}"></span>
          </c:forEach>
          <c:forEach var="job" items="${openScheduledJobs}">
            <span class="map-job-item" data-kind="SCHEDULED" data-code="<c:out value='${job.bookingCode}' />"
                  data-service="<c:out value='${job.serviceName}' />" data-dist="${job.distanceKm}"
                  data-lat="${job.pickupLat}" data-lng="${job.pickupLng}"></span>
          </c:forEach>
        </div>
      </section>
    </c:if>

    <!-- Danh sách ca được phân công -->
    </div>
      <c:choose>
        <c:when test="${empty shifts}">
          <div class="bg-white rounded-3xl border border-slate-200 p-10 text-center shadow-sm">
            <i class="fa-regular fa-calendar-xmark text-4xl text-slate-300 mb-3"></i>
            <h2 class="text-lg font-bold text-slate-700">Bạn chưa nhận ca làm việc nào</h2>
            <p class="text-sm text-slate-500 mt-1">Bật Online để được quét đơn Đặt ngay hoặc vào tab Danh sách đơn để nhận lịch Đặt trước.</p>
          </div>
        </c:when>
        <c:otherwise>
          <div class="space-y-4">
            <c:forEach var="s" items="${shifts}">
              <div data-status="${s.bookingStatus}"
                   class="shift-card bg-white rounded-3xl border border-slate-200 p-6 shadow-sm flex flex-col lg:flex-row lg:items-center justify-between gap-6 ${s.startTime.time > nowMillis ? 'opacity-85' : ''}">
                <div class="space-y-3 flex-1">
                  <div class="flex flex-wrap items-center gap-2">
                    <span class="px-3 py-1 rounded-full bg-slate-100 text-slate-800 text-xs font-extrabold tracking-wide">#${s.bookingCode}</span>
                    <span class="px-3 py-1 rounded-full text-xs font-bold ${s.bookingMode == 'INSTANT' ? 'bg-amber-50 text-amber-700' : 'bg-indigo-50 text-indigo-700'}">
                      ${s.modeDisplay}
                    </span>
                    <c:choose>
                      <c:when test="${s.bookingStatus == 'CONFIRMED' || s.bookingStatus == 'CHECKIN_PENDING_OVERRIDE'}">
                        <span class="px-3 py-1 rounded-full bg-amber-100 text-amber-800 text-xs font-bold">Chờ Check-in</span>
                      </c:when>
                      <c:when test="${s.bookingStatus == 'IN_PROGRESS' || (s.bookingStatus == 'WAIT_REPORT' && !s.hasReport)}">
                        <span class="px-3 py-1 rounded-full bg-emerald-100 text-emerald-800 text-xs font-bold">Đang trong ca — Cần báo cáo sau ca</span>
                      </c:when>
                      <c:when test="${s.bookingStatus == 'PENDING_FINAL_PAYMENT'}">
                        <span class="px-3 py-1 rounded-full bg-orange-100 text-orange-800 text-xs font-bold">Chờ khách thanh toán sau để Check-out</span>
                      </c:when>
                      <c:when test="${s.bookingStatus == 'READY_TO_CHECKOUT' || (s.bookingStatus == 'WAIT_REPORT' && s.hasReport)}">
                        <span class="px-3 py-1 rounded-full bg-indigo-100 text-indigo-800 text-xs font-bold">Sẵn sàng Check-out</span>
                      </c:when>
                      <c:when test="${s.bookingStatus == 'COMPLETED'}">
                        <span class="px-3 py-1 rounded-full bg-teal-100 text-teal-800 text-xs font-bold">Đã Check-out hoàn tất</span>
                      </c:when>
                      <c:when test="${s.bookingStatus == 'RELEASED'}">
                        <span class="px-3 py-1 rounded-full bg-amber-100 text-amber-800 text-xs font-bold">Đã nhả ca</span>
                      </c:when>
                      <c:when test="${s.bookingStatus == 'CANCELLED'}">
                        <span class="px-3 py-1 rounded-full bg-rose-100 text-rose-800 text-xs font-bold">Đã hủy</span>
                      </c:when>
                      <c:otherwise>
                        <span class="px-3 py-1 rounded-full bg-slate-100 text-slate-700 text-xs font-bold"><c:out value="${s.bookingStatusDisplay}" /></span>
                      </c:otherwise>
                    </c:choose>

                    <c:if test="${s.bookingStatus != 'RELEASED'}">
                      <span class="px-3 py-1 rounded-full border text-xs font-semibold ${s.paymentStatus == 'PAID' ? 'bg-emerald-50 text-emerald-700 border-emerald-200' : 'bg-orange-50 text-orange-700 border-orange-200'}">
                        ${s.paymentDisplay}
                      </span>
                    </c:if>
                    <c:if test="${s.earlyCheckedInMinutes > 30}">
                      <span class="px-3 py-1 rounded-full bg-sky-50 border border-sky-200 text-sky-800 text-xs font-bold">
                        <i class="fa-solid fa-clock-rotate-left mr-1"></i>Check-in sớm ${s.earlyCheckedInMinutes} phút
                      </span>
                    </c:if>
                  </div>

                  <div>
                    <h3 class="text-lg font-extrabold text-slate-900">
                      ${s.recipientDisplay}
                      <span class="text-sm font-semibold text-brand-700 ml-2">&bull; ${s.serviceName}</span>
                    </h3>
                  </div>

                  <div class="flex flex-wrap gap-x-6 gap-y-1 text-sm text-slate-600">
                    <div class="flex items-center gap-1.5">
                      <i class="fa-regular fa-clock text-brand-600"></i>
                      <span class="font-semibold">
                        <span class="text-slate-500 font-normal">Lịch đặt (dự kiến):</span>
                        <fmt:formatDate value="${s.startTime}" pattern="dd/MM/yyyy  HH:mm"/> - <fmt:formatDate value="${s.endTime}" pattern="HH:mm"/>
                      </span>
                    </div>
                    <c:if test="${not empty s.pickupAddress}">
                      <div class="flex items-center gap-1.5">
                        <i class="fa-solid fa-location-dot text-rose-500"></i>
                        <span>${s.pickupAddress}</span>
                      </div>
                    </c:if>
                    <c:if test="${s.totalAmount != null}">
                      <div class="flex items-center gap-1.5 font-bold text-teal-700">
                        <i class="fa-solid fa-coins"></i> Giá đơn: <fmt:formatNumber value="${s.totalAmount}" type="number" maxFractionDigits="0" /> VNĐ
                      </div>
                    </c:if>
                  </div>

                  <c:if test="${not empty s.checkinTime}">
                    <div class="inline-flex flex-wrap items-center gap-x-3 gap-y-1 rounded-xl bg-emerald-50/80 border border-emerald-200/80 px-3 py-1.5 text-xs text-emerald-900">
                      <span class="font-bold">
                        <i class="fa-solid fa-stopwatch text-emerald-600 mr-1"></i>Thực tế:
                        <fmt:formatDate value="${s.checkinTime}" pattern="HH:mm dd/MM"/>
                        <c:choose>
                          <c:when test="${not empty s.checkoutTime}">
                            &ndash; <fmt:formatDate value="${s.checkoutTime}" pattern="HH:mm dd/MM"/>
                            <c:if test="${not empty s.actualDurationDisplay}">
                              <span class="text-emerald-700 font-semibold">(${s.actualDurationDisplay})</span>
                            </c:if>
                          </c:when>
                          <c:otherwise>
                            &ndash; đang thực hiện
                          </c:otherwise>
                        </c:choose>
                      </span>
                      <c:if test="${not empty s.checkinMethodDisplay}">
                        <span class="text-emerald-700">&bull; <c:out value="${s.checkinMethodDisplay}" /></span>
                      </c:if>
                    </div>
                  </c:if>

                  <c:if test="${not empty s.earlyCheckinReason}">
                    <div class="rounded-xl bg-sky-50 border border-sky-200 px-3 py-1.5 text-xs text-sky-900">
                      <i class="fa-solid fa-comment-dots text-sky-600 mr-1"></i>
                      <strong>Lý do Check-in sớm:</strong> <c:out value="${s.earlyCheckinReason}" />
                    </div>
                  </c:if>

                  <c:if test="${not empty s.cancelReason}">
                    <div class="rounded-2xl ${s.bookingStatus == 'RELEASED' ? 'bg-amber-50 border-amber-200 text-amber-800' : 'bg-rose-50 border-rose-200 text-rose-700'} border px-3.5 py-2 text-xs">
                      <i class="fa-solid fa-circle-info mr-1"></i>
                      <strong>${s.bookingStatus == 'RELEASED' ? 'Lý do nhả ca:' : 'Lý do hủy:'}</strong>
                      <c:out value="${s.cancelReason}" />
                    </div>
                  </c:if>

                  <c:choose>
                    <c:when test="${canViewHealthProfile}">
                      <div class="grid sm:grid-cols-2 gap-3 pt-1">
                        <div class="rounded-2xl bg-slate-50 border border-slate-200/80 px-3.5 py-2.5">
                          <div class="text-[11px] font-bold uppercase tracking-wider text-slate-400">Bệnh nền</div>
                          <div class="text-sm text-slate-800 font-medium mt-0.5"><c:out value="${not empty s.chronicConditions ? s.chronicConditions : 'Không ghi nhận'}"/></div>
                        </div>
                        <div class="rounded-2xl bg-amber-50/60 border border-amber-200/70 px-3.5 py-2.5">
                          <div class="text-[11px] font-bold uppercase tracking-wider text-amber-700/80">Ghi chú chăm sóc</div>
                          <div class="text-sm text-slate-800 mt-0.5"><c:out value="${not empty s.healthNotes ? s.healthNotes : 'Không có ghi chú thêm'}"/></div>
                        </div>
                      </div>
                    </c:when>
                    <c:otherwise>
                      <div class="rounded-2xl bg-slate-50 border border-slate-200/80 px-3.5 py-2.5 text-xs text-slate-600 flex items-center gap-2">
                        <i class="fa-solid fa-lock text-amber-600"></i>
                        <span>Thông tin bệnh nền và hồ sơ bệnh án được ẩn đối với điều dưỡng <strong>Hợp đồng cộng tác viên</strong>.</span>
                      </div>
                    </c:otherwise>
                  </c:choose>
                </div>

                <!-- Cột phải: Xem bệnh án + Vòng đời Check-in -> Báo cáo sau ca -> (Chờ trả sau) -> Check-out -->
                <div class="flex flex-col sm:flex-row lg:flex-col gap-2.5 lg:w-56 shrink-0 justify-end">
                  <c:if test="${s.bookingStatus != 'CANCELLED' && s.bookingStatus != 'RELEASED' && s.bookingStatus != 'WAIT_REPORT' && s.bookingStatus != 'PENDING_FINAL_PAYMENT' && s.bookingStatus != 'READY_TO_CHECKOUT' && s.bookingStatus != 'COMPLETED'}">
                    <c:choose>
                      <c:when test="${canViewHealthProfile}">
                        <a href="${pageContext.request.contextPath}/caregiver/health-profile?bookingId=${s.bookingId}"
                           class="w-full px-4 py-2.5 rounded-xl bg-sky-50 hover:bg-sky-100 text-sky-800 border border-sky-200 text-sm font-bold transition flex items-center justify-center gap-2">
                          <i class="fa-solid fa-file-medical"></i> Xem hồ sơ bệnh án
                        </a>
                      </c:when>
                      <c:otherwise>
                        <div class="w-full px-4 py-2.5 rounded-xl bg-slate-100 text-slate-500 border border-slate-200 text-xs font-bold flex items-center justify-center gap-2 select-none"
                             title="Chỉ điều dưỡng Hợp đồng lao động chính thức mới được xem hồ sơ bệnh án">
                          <i class="fa-solid fa-lock"></i> Chỉ HĐ lao động xem bệnh án
                        </div>
                      </c:otherwise>
                    </c:choose>
                  </c:if>

                  <c:choose>
                    <c:when test="${s.bookingStatus == 'CONFIRMED' || s.bookingStatus == 'CHECKIN_PENDING_OVERRIDE'}">
                      <a href="${pageContext.request.contextPath}/caregiver/checkin?bookingId=${s.bookingId}"
                         class="w-full px-4 py-2.5 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-sm font-bold shadow-sm transition flex items-center justify-center gap-2">
                        <i class="fa-solid fa-location-crosshairs"></i> Check-in GPS / OTP
                      </a>
                      <button type="button" onclick="openCaregiverCancelModal('${s.bookingId}', '${s.bookingCode}')"
                              class="w-full px-4 py-2.5 rounded-xl bg-white hover:bg-rose-50 text-rose-600 border border-rose-500 text-sm font-bold transition flex items-center justify-center gap-2">
                        <i class="fa-solid fa-xmark"></i> Hủy / Nhả ca
                      </button>
                    </c:when>

                    <c:when test="${s.bookingStatus == 'IN_PROGRESS' || ((s.bookingStatus == 'WAIT_REPORT' || s.bookingStatus == 'PENDING_FINAL_PAYMENT') && !s.hasReport)}">
                      <button type="button"
                              class="open-report-modal w-full px-4 py-2.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-bold shadow-sm transition flex items-center justify-center gap-2"
                              data-booking-id="${s.bookingId}"
                              data-booking-code="<c:out value='${s.bookingCode}' />"
                              data-service-name="<c:out value='${s.serviceName}' />">
                        <i class="fa-solid fa-file-medical"></i> Nộp báo cáo sau ca
                      </button>
                    </c:when>

                    <c:when test="${s.bookingStatus == 'PENDING_FINAL_PAYMENT' && s.hasReport}">
                      <div class="rounded-xl bg-orange-50 border border-orange-200 px-3 py-2 text-xs text-orange-800 font-semibold text-center">
                        <i class="fa-solid fa-hourglass-half mr-1"></i> Chờ khách thanh toán xong mới mở Check-out
                      </div>
                    </c:when>

                    <c:when test="${(s.bookingStatus == 'READY_TO_CHECKOUT' || (s.bookingStatus == 'WAIT_REPORT' && s.hasReport)) && s.paymentStatus == 'PAID'}">
                      <a href="${pageContext.request.contextPath}/caregiver/checkout?bookingId=${s.bookingId}"
                         class="w-full px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-bold shadow-sm transition flex items-center justify-center gap-2">
                        <i class="fa-solid fa-flag-checkered"></i> Xác nhận Check-out
                      </a>
                    </c:when>
                  </c:choose>
                  <c:if test="${(s.bookingStatus == 'IN_PROGRESS' || s.bookingStatus == 'WAIT_REPORT' || s.bookingStatus == 'PENDING_FINAL_PAYMENT' || s.bookingStatus == 'READY_TO_CHECKOUT') && s.paymentStatus != 'PAID'}">
                    <a href="${pageContext.request.contextPath}/payment/vnpay/create?bookingId=${s.bookingId}"
                       class="w-full px-4 py-2.5 rounded-xl bg-amber-600 hover:bg-amber-700 text-white text-sm font-bold shadow-sm transition flex items-center justify-center gap-2">
                      <i class="fa-solid fa-credit-card"></i> Thanh toán
                    </a>
                  </c:if>
                </div>
              </div>
            </c:forEach>
          </div>
        </c:otherwise>
      </c:choose>
    </div>

    <!-- Tab 2: Danh sách đơn Đặt trước -->
    <%-- Minitab danh sách đơn Đặt trước: nhấn Nhận đơn (action=claim) gửi POST tới CaregiverShiftController (/caregiver/shift) --%>
    <div id="tab-open" class="hidden space-y-4">
      <div class="flex items-center gap-2.5">
        <h2 class="text-base font-extrabold text-slate-900">
          <i class="fa-regular fa-calendar-check text-brand-600 mr-1.5"></i> Danh sách đơn Đặt trước (Tương lai)
        </h2>
        <span class="text-sm font-extrabold px-3 py-1 rounded-full bg-brand-50 text-brand-700">${openScheduledJobs.size()} đơn</span>
      </div>
      <c:choose>
        <c:when test="${empty openScheduledJobs}">
          <div class="bg-white rounded-3xl border border-slate-200 p-10 text-center space-y-2 shadow-sm">
            <i class="fa-regular fa-calendar-check text-3xl text-slate-300"></i>
            <p class="font-semibold text-slate-700">Hiện chưa có đơn Đặt trước nào khớp chuyên môn và rảnh lịch của bạn.</p>
          </div>
        </c:when>
        <c:otherwise>
          <c:forEach var="job" items="${openScheduledJobs}">
            <div class="bg-white rounded-3xl border border-slate-200 p-5 sm:p-6 shadow-sm flex flex-col sm:flex-row sm:items-start sm:justify-between gap-4">
              <div class="space-y-2.5 flex-1">
                <div class="flex flex-wrap items-center gap-2">
                  <span class="font-mono text-xs font-bold text-slate-500">#${job.bookingCode}</span>
                  <span class="px-2.5 py-0.5 rounded-full text-xs font-bold bg-indigo-100 text-indigo-800">Đặt trước</span>
                  <span class="px-2.5 py-0.5 rounded-full text-xs font-bold ${job.paymentStatus == 'PAID' ? 'bg-emerald-100 text-emerald-800' : 'bg-amber-100 text-amber-800'}">
                    ${job.paymentStatus == 'PAID' ? 'Đã thanh toán' : 'Chưa thanh toán (Trả sau)'}
                  </span>
                </div>
                <div class="text-lg font-extrabold text-slate-900">${job.serviceName} &bull; ${job.recipientDisplay}</div>
                <div class="flex flex-wrap items-center gap-4 text-sm text-slate-600">
                  <div class="flex items-center gap-1.5">
                    <i class="fa-solid fa-location-dot text-rose-500"></i>
                    <span>${job.pickupAddress}</span>
                    <c:if test="${not empty job.distanceKm}"> (<fmt:formatNumber value="${job.distanceKm}" maxFractionDigits="1"/> km)</c:if>
                  </div>
                  <div class="flex items-center gap-1.5 font-bold text-teal-700">
                    <i class="fa-solid fa-coins"></i> Giá đơn: <fmt:formatNumber value="${job.totalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> VNĐ
                  </div>
                </div>
              </div>
              <div class="flex flex-col items-start sm:items-end gap-2 shrink-0">
                <span class="text-base font-extrabold text-slate-800">
                  <i class="fa-regular fa-clock mr-1 text-brand-600"></i>
                  <fmt:formatDate value="${job.startTime}" pattern="dd/MM  HH:mm"/> - <fmt:formatDate value="${job.endTime}" pattern="HH:mm"/>
                </span>
                <form action="${pageContext.request.contextPath}/caregiver/shift" method="POST">
                  <input type="hidden" name="bookingId" value="${job.bookingId}" />
                  <button type="submit" name="action" value="accept"
                          class="px-5 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-bold shadow-sm transition">
                    Chủ động nhận lịch
                  </button>
                </form>
              </div>
            </div>
          </c:forEach>
        </c:otherwise>
      </c:choose>
    </div>
  </main>

  <!-- Modal báo cáo sau ca: dùng chung 1 form chuẩn cho tất cả dịch vụ -->
  <div id="reportModal" class="fixed inset-0 z-50 hidden items-center justify-center bg-slate-900/50 p-4">
    <div class="bg-white rounded-3xl max-w-2xl w-full p-6 shadow-2xl space-y-4 max-h-[92vh] overflow-y-auto">
      <div class="flex items-center justify-between border-b border-slate-100 pb-3">
        <h2 class="text-lg font-extrabold text-slate-900">
          Nộp Báo cáo sau ca <span id="reportBookingCode" class="text-brand-600"></span>
        </h2>
        <button type="button" onclick="closeReportModal()" class="text-slate-400 hover:text-slate-600 text-xl">&times;</button>
      </div>

      <form id="postShiftReportForm" action="${pageContext.request.contextPath}/caregiver/shift" method="POST" class="space-y-4">
        <input type="hidden" name="action" value="submit_report" />
        <input type="hidden" name="bookingId" id="reportBookingId" />
        <div class="rounded-xl bg-brand-50 border border-brand-100 px-4 py-3">
          <div class="text-xs font-semibold text-brand-700">Dịch vụ</div>
          <div id="reportServiceName" class="font-bold text-slate-900"></div>
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Sự cố nhỏ (nếu có)</label>
          <textarea name="minorIncidents" maxlength="500" rows="2"
                    class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                    placeholder="Ghi nhận sự cố nhỏ hoặc phản ứng bất thường trong ca (nếu có)"></textarea>
        </div>

        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Tóm tắt tình trạng sức khỏe &amp; công việc đã thực hiện <span class="text-rose-500">*</span></label>
          <textarea name="healthSummary" id="reportHealthSummary" rows="4" maxlength="1000" required
                    class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                    placeholder="Nhập tình trạng sức khỏe, các chăm sóc đã thực hiện và lưu ý bàn giao cho người nhà"></textarea>
        </div>

        <div class="flex justify-end gap-2 pt-2">
          <button type="button" onclick="closeReportModal()" class="px-4 py-2 rounded-xl border border-slate-300 text-slate-700 text-sm font-semibold">
            Đóng
          </button>
          <button type="submit" class="px-6 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold">
            Lưu báo cáo &amp; Tiếp tục
          </button>
        </div>
      </form>
    </div>
  </div>

  <script>
    function openReportModal(bookingId, bookingCode, serviceName) {
      const form = document.getElementById('postShiftReportForm');
      if (form) form.reset();
      document.getElementById('reportBookingId').value = bookingId;
      document.getElementById('reportBookingCode').textContent = '#' + bookingCode;
      document.getElementById('reportServiceName').textContent = serviceName || '';
      const modal = document.getElementById('reportModal');
      modal.classList.remove('hidden');
      modal.classList.add('flex');
    }

    document.querySelectorAll('.open-report-modal').forEach(button => {
      button.addEventListener('click', () => openReportModal(
        button.dataset.bookingId, button.dataset.bookingCode, button.dataset.serviceName
      ));
    });

    function closeReportModal() {
      const modal = document.getElementById('reportModal');
      modal.classList.add('hidden');
      modal.classList.remove('flex');
    }

    function switchShiftTab(tab, btn) {
      document.querySelectorAll('.shift-tab').forEach(b => {
        b.className = 'shift-tab px-4 py-2 rounded-xl text-sm font-bold transition text-slate-600 hover:text-slate-900';
      });
      if (btn) {
        btn.className = 'shift-tab px-4 py-2 rounded-xl text-sm font-bold transition bg-white text-brand-700 shadow-sm';
      }

      const assignedPanel = document.getElementById('tab-assigned');
      const openPanel = document.getElementById('tab-open');
      const assignedOnly = document.getElementById('assignedOnlySection');
      if (assignedOnly) assignedOnly.classList.toggle('hidden', tab !== 'assigned');
      if (tab === 'open') {
        assignedPanel.classList.add('hidden');
        openPanel.classList.remove('hidden');
      } else {
        openPanel.classList.add('hidden');
        assignedPanel.classList.remove('hidden');
        document.querySelectorAll('.shift-card').forEach(card => {
          const s = card.dataset.status;
          const isHist = (s === 'COMPLETED' || s === 'CANCELLED' || s === 'RELEASED');
          card.style.display = (tab === 'history' ? isHist : !isHist) ? '' : 'none';
        });
      }
    }
    function submitWithBrowserGps(event, form, shouldAcquireGps) {
      if (!shouldAcquireGps || form.dataset.gpsDone === '1' || !navigator.geolocation) {
        return true;
      }
      event.preventDefault();
      const btn = form.querySelector('button[type="submit"]');
      if (btn) btn.disabled = true;

      let submitted = false;
      const finishSubmit = () => {
        if (submitted) return;
        submitted = true;
        form.dataset.gpsDone = '1';
        form.submit();
      };

      CareNestMap.acquireBrowserGps(
        pos => {
          const latEl = form.querySelector('input[name="lat"]');
          const lngEl = form.querySelector('input[name="lng"]');
          if (latEl) latEl.value = pos.coords.latitude.toFixed(7);
          if (lngEl) lngEl.value = pos.coords.longitude.toFixed(7);
          finishSubmit();
        },
        () => finishSubmit()
      );
      setTimeout(finishSubmit, 9500);
      return false;
    }

    let caregiverMapInstance = null;
    function toggleCaregiverMap() {
      const panel = document.getElementById('caregiverMapPanel');
      const btn = document.getElementById('toggleMapBtn');
      if (!panel || !btn) return;
      const hidden = panel.classList.toggle('hidden');
      btn.textContent = hidden ? 'Xem bản đồ' : 'Thu gọn bản đồ';
      if (!hidden && caregiverMapInstance) {
        setTimeout(() => caregiverMapInstance.invalidateSize(), 150);
      }
    }

    function initCaregiverMap() {
      const lat = Number('${caregiverLoc != null ? caregiverLoc.effectiveLat : 0}');
      const lng = Number('${caregiverLoc != null ? caregiverLoc.effectiveLng : 0}');
      const isLive = ${caregiverLoc != null && caregiverLoc.liveGps ? 'true' : 'false'};
      if (!CareNestMap.isValidLatLng(lat, lng)) return;

      caregiverMapInstance = CareNestMap.createMap('caregiverLiveMap', lat, lng, 15);
      if (!caregiverMapInstance) return;

      const myIcon = CareNestMap.createPinIcon('#0D9488', 'fa-solid fa-user-nurse');
      const myMarker = L.marker([lat, lng], { icon: myIcon }).addTo(caregiverMapInstance);
      myMarker.bindPopup(isLive ? '<strong>Vị trí GPS hiện tại của bạn</strong>' : '<strong>Vị trí đăng ký mặc định</strong>').openPopup();

      const bounds = L.latLngBounds([[lat, lng]]);
      let hasJobPins = false;
      document.querySelectorAll('#mapJobsData .map-job-item').forEach(item => {
        const jLat = Number(item.dataset.lat);
        const jLng = Number(item.dataset.lng);
        if (!CareNestMap.isValidLatLng(jLat, jLng)) return;
        hasJobPins = true;
        const isInstant = item.dataset.kind === 'INSTANT';
        const icon = CareNestMap.createPinIcon(isInstant ? '#D97706' : '#4F46E5',
          isInstant ? 'fa-solid fa-bolt' : 'fa-regular fa-calendar-check');
        const marker = L.marker([jLat, jLng], { icon }).addTo(caregiverMapInstance);
        marker.bindPopup('<strong>#' + CareNestMap.escapeHtml(item.dataset.code) + '</strong><br/>'
          + CareNestMap.escapeHtml(item.dataset.service) + '<br/>Cách bạn khoảng '
          + CareNestMap.escapeHtml(item.dataset.dist) + ' km');
        bounds.extend([jLat, jLng]);
      });

      if (hasJobPins) {
        caregiverMapInstance.fitBounds(bounds, { padding: [30, 30], maxZoom: 15 });
      }
      if (isLive) {
        CareNestMap.reverseGeocode(lat, lng, document.getElementById('caregiverMapAddress'));
      }
    }

    document.addEventListener('DOMContentLoaded', () => {
      const tabParam = new URLSearchParams(window.location.search).get('tab');
      const initialTab = (tabParam === 'open' || tabParam === 'history') ? tabParam : 'assigned';
      switchShiftTab(initialTab, null);
      initCaregiverMap();
    });
  </script>

  <div id="caregiverCancelModal" class="fixed inset-0 z-50 hidden bg-slate-900/50 backdrop-blur-sm flex items-center justify-center p-4">
    <div class="bg-white rounded-3xl border border-slate-200 shadow-2xl w-full max-w-md p-6 space-y-4">
      <div class="flex items-center justify-between border-b border-slate-100 pb-3">
        <h3 class="text-base font-bold text-slate-900">Xác nhận hủy / nhả ca <span id="cgCancelModalCode" class="text-brand-600"></span></h3>
        <button type="button" onclick="closeCaregiverCancelModal()" class="text-slate-400 hover:text-slate-700 text-lg">&times;</button>
      </div>
      <form action="${pageContext.request.contextPath}/caregiver/shift" method="POST" onsubmit="return submitCaregiverCancelModal(event)" class="space-y-4">
        <input type="hidden" name="action" value="cancel" />
        <input type="hidden" id="cgCancelModalBookingId" name="bookingId" value="" />
        <input type="hidden" id="cgCancelModalReason" name="cancelReason" value="" />
        <div class="space-y-2 text-sm text-slate-700">
          <p class="font-semibold text-slate-800">Vui lòng chọn lý do hủy / nhả ca:</p>
          <label class="flex items-center gap-2.5 p-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 cursor-pointer">
            <input type="radio" name="cgCancelReasonRadio" value="Bận lịch đột xuất" onchange="toggleOtherCgCancelReason()" class="text-brand-600" />
            <span>Bận lịch đột xuất</span>
          </label>
          <label class="flex items-center gap-2.5 p-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 cursor-pointer">
            <input type="radio" name="cgCancelReasonRadio" value="Khoảng cách di chuyển quá xa" onchange="toggleOtherCgCancelReason()" class="text-brand-600" />
            <span>Khoảng cách di chuyển quá xa</span>
          </label>
          <label class="flex items-center gap-2.5 p-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 cursor-pointer">
            <input type="radio" name="cgCancelReasonRadio" value="Không phù hợp chuyên môn / thời gian" onchange="toggleOtherCgCancelReason()" class="text-brand-600" />
            <span>Không phù hợp chuyên môn / thời gian</span>
          </label>
          <label class="flex items-center gap-2.5 p-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 cursor-pointer">
            <input type="radio" name="cgCancelReasonRadio" value="OTHER" onchange="toggleOtherCgCancelReason()" class="text-brand-600" />
            <span>Khác</span>
          </label>
        </div>
        <div id="otherCgCancelReasonWrap" class="hidden">
          <textarea id="otherCgCancelReasonInput" rows="3" maxlength="255" placeholder="Điền lý do hủy khác..."
                    class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500"></textarea>
        </div>
        <div class="flex justify-end gap-2 pt-2">
          <button type="button" onclick="closeCaregiverCancelModal()" class="px-4 py-2 rounded-xl border border-slate-300 text-slate-700 text-sm font-semibold hover:bg-slate-50">Đóng</button>
          <button type="submit" class="px-4 py-2 rounded-xl bg-rose-600 hover:bg-rose-700 text-white text-sm font-semibold">Xác nhận hủy</button>
        </div>
      </form>
    </div>
  </div>
  <script>
    function openCaregiverCancelModal(bookingId, bookingCode) {
      document.getElementById('cgCancelModalBookingId').value = bookingId;
      document.getElementById('cgCancelModalCode').textContent = bookingCode ? '#' + bookingCode : '';
      document.querySelectorAll('input[name="cgCancelReasonRadio"]').forEach(r => r.checked = false);
      const otherWrap = document.getElementById('otherCgCancelReasonWrap');
      const otherInput = document.getElementById('otherCgCancelReasonInput');
      if (otherWrap) otherWrap.classList.add('hidden');
      if (otherInput) otherInput.value = '';
      document.getElementById('caregiverCancelModal').classList.remove('hidden');
    }
    function closeCaregiverCancelModal() {
      document.getElementById('caregiverCancelModal').classList.add('hidden');
    }
    function toggleOtherCgCancelReason() {
      const selected = document.querySelector('input[name="cgCancelReasonRadio"]:checked');
      const isOther = selected && selected.value === 'OTHER';
      document.getElementById('otherCgCancelReasonWrap').classList.toggle('hidden', !isOther);
    }
    function submitCaregiverCancelModal(e) {
      const selected = document.querySelector('input[name="cgCancelReasonRadio"]:checked');
      if (!selected) {
        e.preventDefault();
        alert('Vui lòng chọn lý do hủy / nhả ca.');
        return false;
      }
      let reason = selected.value;
      if (reason === 'OTHER') {
        const otherVal = (document.getElementById('otherCgCancelReasonInput').value || '').trim();
        if (!otherVal) {
          e.preventDefault();
          alert('Vui lòng điền lý do hủy khác.');
          return false;
        }
        reason = otherVal;
      }
      document.getElementById('cgCancelModalReason').value = reason;
      return true;
    }
  </script>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
