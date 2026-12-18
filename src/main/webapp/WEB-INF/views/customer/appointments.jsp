<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-7xl w-full mx-auto px-4 py-8 space-y-6">
    <div class="flex flex-wrap items-center justify-between gap-4">
      <div>
        <h1 class="text-2xl font-extrabold text-slate-900">Lịch sử &amp; Đơn chăm sóc</h1>
        <p class="text-sm text-slate-500">Theo dõi trạng thái quét Điều dưỡng, quá trình thực hiện ca và thanh toán sau ca (Pay Later).</p>
      </div>
      <a href="${pageContext.request.contextPath}/customer/booking"
         class="px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold shadow-sm transition inline-flex items-center gap-2">
        <i class="fa-solid fa-calendar-plus"></i> Đặt dịch vụ mới
      </a>
    </div>

    <div id="apptToastContainer" class="fixed bottom-5 right-5 z-50 flex flex-col gap-2 max-w-sm w-[calc(100vw-2.5rem)] pointer-events-none">
    <c:if test="${param.confirmed == '1' || param.payment == 'success'}">
      <div class="appt-toast pointer-events-auto shadow-lg rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Giao dịch thanh toán đã hoàn tất thành công!
      </div>
    </c:if>
    <c:if test="${param.payment == 'pay_later_success'}">
      <div class="appt-toast pointer-events-auto shadow-lg rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Đã chuyển đơn sang hình thức Thanh toán sau (Pay Later) thành công!
      </div>
    </c:if>
    <c:if test="${param.booking == 'duplicate'}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm text-amber-900" role="status">
        Phiếu đặt lịch đã được gửi hoặc hết hiệu lực. Hãy kiểm tra lịch hẹn trước khi đặt lại.
      </div>
    </c:if>
    <c:if test="${param.payment == 'changed'}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm text-amber-900" role="status">
        Đơn đã hết hạn hoặc thông tin thanh toán đã thay đổi. Hãy kiểm tra lại lịch hẹn và giao dịch đang chờ.
      </div>
    </c:if>
    <c:if test="${param.payment == 'refund'}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm text-amber-900" role="status">
        Đã nhận tiền qua VNPay nhưng không thể áp dụng cho đơn này. Giao dịch đang chờ đối soát và hoàn tiền.
      </div>
    </c:if>
    <c:if test="${param.payment == 'failed'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700 font-medium">
        <i class="fa-solid fa-circle-exclamation mr-1.5"></i> Thanh toán không thành công. Bạn có thể thử lại.
      </div>
    </c:if>
    <c:if test="${not empty param.error}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-red-50 border border-red-200 px-4 py-3 text-sm text-red-700 font-medium">
        <i class="fa-solid fa-circle-exclamation mr-1.5"></i>
        <c:choose>
          <c:when test="${param.error == 'invalid_state'}">Trạng thái đơn hàng hoặc yêu cầu thanh toán không hợp lệ.</c:when>
          <c:when test="${param.error == 'invalid_booking'}">Mã đơn đặt lịch không hợp lệ hoặc không tồn tại.</c:when>
          <c:otherwise>Đã xảy ra lỗi. Vui lòng thử lại.</c:otherwise>
        </c:choose>
      </div>
    </c:if>
    <c:if test="${param.rescanned == 'matched'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-radar mr-1.5"></i> Đã quét và ghép được Điều dưỡng trực tuyến quanh bạn!
      </div>
    </c:if>
    <c:if test="${param.rescanned == 'searching'}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm text-amber-800 font-medium">
        <i class="fa-solid fa-hourglass-half mr-1.5"></i> Hiện chưa có Điều dưỡng Online rảnh trong bán kính. Hệ thống tiếp tục tự động quét mỗi 30 giây.
      </div>
    </c:if>
    <c:if test="${param.caregiverChanged == '1'}">
      <div class="rounded-2xl bg-sky-50 border border-sky-200 px-4 py-3 text-sm text-sky-800 font-medium">
        <i class="fa-solid fa-rotate mr-1.5"></i> Đã nhả Điều dưỡng cũ và mở quét / tìm Điều dưỡng mới!
      </div>
    </c:if>
    <c:if test="${param.cancelled == '1'}">
      <div class="rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm text-amber-800 font-medium">
        <i class="fa-solid fa-ban mr-1.5"></i> Đã hủy đơn thành công.
        <c:if test="${param.refundRequired == '1'}">
          Đơn đã thanh toán trước nên được đánh dấu <strong>Chờ hoàn tiền ngoài hệ thống (REFUND_REQUIRED)</strong> để CSKH hoàn tiền trực tiếp cho bạn.
        </c:if>
      </div>
    </c:if>
    <c:if test="${param.reviewed == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-star mr-1.5"></i> Cảm ơn bạn đã gửi đánh giá!
      </div>
    </c:if>
    <c:if test="${param.checkinApproved == '1'}">
      <div class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Đã xác nhận Điều dưỡng đến nơi! Ca chăm sóc chính thức bắt đầu.
      </div>
    </c:if>
    <c:if test="${param.checkinApproved == '0'}">
      <div class="appt-toast pointer-events-auto shadow-lg rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm text-rose-800 font-medium">
        <i class="fa-solid fa-circle-exclamation mr-1.5"></i> Không thể xác nhận Check-in lúc này (có thể ca đã bắt đầu hoặc điều dưỡng đang vướng ca khác).
      </div>
    </c:if>
    <c:if test="${param.checkinRejected == '1'}">
      <div class="appt-toast pointer-events-auto shadow-lg rounded-2xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm text-amber-800 font-medium">
        <i class="fa-solid fa-rotate-left mr-1.5"></i> Đã từ chối xác nhận từ xa. Đơn quay về trạng thái Đã xác nhận để bạn đổi điều dưỡng hoặc chờ điều dưỡng đến đúng địa chỉ.
      </div>
    </c:if>
    <c:if test="${param.incidentReported == '1'}">
      <div class="appt-toast pointer-events-auto shadow-lg rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Đã gửi phản ánh tới nhân viên hỗ trợ! Chúng tôi sẽ kiểm tra và liên hệ bạn ngay.
      </div>
    </c:if>
    <c:if test="${not empty param.incidentError}">
      <div class="appt-toast pointer-events-auto shadow-lg rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm text-rose-800 font-medium">
        <i class="fa-solid fa-triangle-exclamation mr-1.5"></i>
        <c:choose>
          <c:when test="${param.incidentError == 'already_open'}">Đơn này đã có phản ánh đang chờ tổng đài xử lý.</c:when>
          <c:when test="${param.incidentError == 'missing_details'}">Vui lòng mô tả thêm chi tiết sự cố (tối thiểu 5 ký tự).</c:when>
          <c:when test="${param.incidentError == 'not_eligible'}">Chỉ gửi được phản ánh cho các lịch chăm sóc đã bắt đầu hoặc đã kết thúc.</c:when>
          <c:otherwise>Không thể gửi báo cáo sự cố lúc này. Vui lòng thử lại.</c:otherwise>
        </c:choose>
      </div>
    </c:if>
    </div>

    <div class="flex flex-wrap gap-2 bg-slate-100 p-1.5 rounded-2xl w-fit">
      <button type="button" onclick="filterAppointments('ALL', this)" class="appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition bg-white text-brand-700 shadow-sm">Tất cả</button>
      <button type="button" onclick="filterAppointments('WAITING', this)" class="appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition text-slate-600 hover:text-slate-900">Đang quét / Chờ nhận</button>
      <button type="button" onclick="filterAppointments('CONFIRMED', this)" class="appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition text-slate-600 hover:text-slate-900">Đã xác nhận</button>
      <button type="button" onclick="filterAppointments('IN_PROGRESS', this)" class="appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition text-slate-600 hover:text-slate-900">Đang thực hiện</button>
      <button type="button" onclick="filterAppointments('COMPLETED', this)" class="appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition text-slate-600 hover:text-slate-900">Hoàn thành</button>
      <button type="button" onclick="filterAppointments('CANCELLED', this)" class="appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition text-slate-600 hover:text-slate-900">Đã hủy</button>
    </div>

    <div class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm">
      <c:choose>
        <c:when test="${empty bookings}">
          <div class="text-center py-12 text-slate-500">
            <div class="w-16 h-16 rounded-2xl bg-slate-100 text-slate-400 flex items-center justify-center mx-auto mb-3">
              <i class="fa-solid fa-calendar-check text-2xl"></i>
            </div>
            <p class="font-semibold text-slate-700">Chưa có đơn chăm sóc nào</p>
            <p class="text-sm mt-1">Hãy đặt dịch vụ Đặt ngay hoặc Đặt trước để kết nối Điều dưỡng.</p>
          </div>
        </c:when>
        <c:otherwise>
          <div class="space-y-4">
            <c:forEach var="b" items="${bookings}">
              <div data-status="${b.bookingStatus}" class="appt-card rounded-2xl border border-slate-200 p-5 flex flex-col lg:flex-row lg:items-center justify-between gap-4 hover:border-brand-300 transition">
                <div class="space-y-1.5 flex-1">
                  <div class="flex flex-wrap items-center gap-2">
                    <span class="font-mono text-xs font-bold px-2.5 py-1 rounded-lg bg-slate-100 text-slate-700">${b.bookingCode}</span>
                    <span class="text-xs font-bold px-2.5 py-1 rounded-full ${b.bookingMode == 'INSTANT' ? 'bg-amber-100 text-amber-800' : 'bg-indigo-100 text-indigo-800'}">
                      ${b.bookingMode == 'INSTANT' ? 'Đặt ngay' : 'Đặt trước'}
                    </span>
                    <span class="text-xs font-semibold px-2.5 py-1 rounded-full bg-brand-50 text-brand-700">
                      <c:choose>
                        <c:when test="${b.bookingStatus == 'PENDING_PAYMENT'}">Chờ thanh toán</c:when>
                        <c:when test="${b.bookingStatus == 'SEARCHING_CAREGIVER'}">Đang tìm Điều dưỡng</c:when>
                        <c:when test="${b.bookingStatus == 'WAIT_CAREGIVER_ACCEPT'}">Chờ Điều dưỡng nhận lịch</c:when>
                        <c:when test="${b.bookingStatus == 'WAIT_REPLACEMENT_CONFIRM'}">Chờ xác nhận đổi Điều dưỡng</c:when>
                        <c:when test="${b.bookingStatus == 'CONFIRMED' || b.bookingStatus == 'CHECKIN_PENDING_OVERRIDE'}">Đã có Điều dưỡng</c:when>
                        <c:when test="${b.bookingStatus == 'IN_PROGRESS'}">Đang chăm sóc (Đã đến nơi)</c:when>
                        <c:when test="${b.bookingStatus == 'WAIT_REPORT'}">Chờ báo cáo sau ca</c:when>
                        <c:when test="${b.bookingStatus == 'PENDING_FINAL_PAYMENT'}">Chờ thanh toán sau ca</c:when>
                        <c:when test="${b.bookingStatus == 'READY_TO_CHECKOUT'}">Đã thanh toán — Chờ hoàn tất ca</c:when>
                        <c:when test="${b.bookingStatus == 'COMPLETED'}">Hoàn thành chăm sóc</c:when>
                        <c:when test="${b.bookingStatus == 'CANCELLED'}">Đã hủy</c:when>
                        <c:otherwise>Đang cập nhật</c:otherwise>
                      </c:choose>
                    </span>
                    <c:if test="${b.earlyCheckedInMinutes != null && b.earlyCheckedInMinutes > 30}">
                      <span class="text-xs font-semibold px-2.5 py-1 rounded-full bg-sky-50 border border-sky-200 text-sky-800">
                        <i class="fa-solid fa-clock-rotate-left mr-1"></i> Điều dưỡng đến sớm ${b.earlyCheckedInMinutes} phút
                      </span>
                    </c:if>
                    <c:set var="payMethodVi">
                      <c:choose>
                        <c:when test="${b.paymentMethod == 'PAY_NOW'}">Thanh toán ngay</c:when>
                        <c:when test="${b.paymentMethod == 'FAMILY_PAY'}">Người thân trả hộ</c:when>
                        <c:when test="${b.paymentMethod == 'PAY_LATER'}">Trả sau</c:when>
                        <c:otherwise>Thanh toán</c:otherwise>
                      </c:choose>
                    </c:set>
                    <span class="text-xs font-semibold px-2.5 py-1 rounded-full ${b.paymentStatus == 'REFUND_REQUIRED' ? 'bg-rose-100 text-rose-800' : (b.paymentStatus == 'PAID' ? 'bg-emerald-100 text-emerald-800' : 'bg-slate-100 text-slate-700')}">
                      <c:choose>
                        <c:when test="${b.paymentStatus == 'PAID'}">${payMethodVi} - Đã thanh toán</c:when>
                        <c:when test="${b.paymentStatus == 'REFUND_REQUIRED'}">Chờ hoàn tiền ngoài hệ thống</c:when>
                        <c:when test="${b.paymentStatus == 'REFUNDED_EXTERNAL'}">Đã hoàn tiền ngoài hệ thống</c:when>
                        <c:otherwise>${payMethodVi} - Chưa thanh toán</c:otherwise>
                      </c:choose>
                    </span>
                  </div>

                  <h3 class="text-base font-bold text-slate-900">${b.serviceName}</h3>
                  <div class="text-sm text-slate-600 flex flex-wrap gap-x-5 gap-y-1">
                    <span>
                      <i class="fa-regular fa-clock mr-1 text-slate-400"></i>
                      <span class="text-slate-500">Lịch hẹn (dự kiến):</span>
                      <strong class="font-semibold text-slate-800">
                        <fmt:formatDate value="${b.startTimeTs}" pattern="dd/MM/yyyy  HH:mm"/> - <fmt:formatDate value="${b.endTimeTs}" pattern="HH:mm"/>
                      </strong>
                    </span>
                    <span><i class="fa-solid fa-location-dot mr-1 text-slate-400"></i> ${b.pickupAddress}</span>
                    <span class="font-semibold text-brand-700"><fmt:formatNumber value="${b.totalAmount}" type="number" groupingUsed="true" maxFractionDigits="0" /> VNĐ</span>
                  </div>

                  <c:if test="${not empty b.checkinTimeTs}">
                    <div class="inline-flex flex-wrap items-center gap-x-3 gap-y-1 rounded-xl bg-emerald-50 border border-emerald-200 px-3 py-1.5 text-xs text-emerald-900">
                      <span class="font-bold">
                        <i class="fa-solid fa-stopwatch text-emerald-600 mr-1"></i>Thực tế chăm sóc:
                        <fmt:formatDate value="${b.checkinTimeTs}" pattern="HH:mm dd/MM"/>
                        <c:choose>
                          <c:when test="${not empty b.checkoutTimeTs}">
                            &ndash; <fmt:formatDate value="${b.checkoutTimeTs}" pattern="HH:mm dd/MM"/>
                            <c:if test="${not empty b.actualDurationDisplay}">
                              <span class="text-emerald-700 font-semibold">(${b.actualDurationDisplay})</span>
                            </c:if>
                          </c:when>
                          <c:otherwise>
                            &ndash; đang thực hiện
                          </c:otherwise>
                        </c:choose>
                      </span>
                      <c:if test="${not empty b.checkinMethodDisplay}">
                        <span class="text-emerald-700">&bull; <c:out value="${b.checkinMethodDisplay}" /></span>
                      </c:if>
                    </div>
                  </c:if>

                  <div class="mt-2 rounded-xl bg-slate-50 border border-slate-200 p-3 text-xs text-slate-700 space-y-1">
                    <div class="font-bold text-slate-900">Thông tin Điều dưỡng:</div>
                    <c:choose>
                      <c:when test="${not empty b.caregiverName}">
                        <div class="flex flex-wrap gap-x-4 gap-y-1">
                          <span><strong>Họ tên:</strong> <span class="text-brand-700 font-semibold">${b.caregiverName}</span></span>
                          <span><strong>SĐT:</strong> ${b.caregiverPhone}</span>
                          <span><strong>Kinh nghiệm:</strong> ${b.caregiverExp} năm</span>
                          <span><strong>Đánh giá:</strong> ★ ${b.caregiverRating}</span>
                        </div>
                        <c:if test="${(b.bookingStatus == 'CONFIRMED' || b.bookingStatus == 'CHECKIN_PENDING_OVERRIDE') && not empty b.evvOtp}">
                          <div class="mt-2 inline-flex flex-wrap items-center gap-2 rounded-lg bg-emerald-50 border border-emerald-200 px-2.5 py-1.5 text-emerald-900">
                            <i class="fa-solid fa-key text-emerald-600"></i>
                            <span>Mã EVV OTP dự phòng khi Check-in:</span>
                            <strong class="font-mono text-sm tracking-widest text-emerald-700"><c:out value="${b.evvOtp}" /></strong>
                            <span class="text-[11px] text-emerald-700">(Đọc cho Điều dưỡng nếu GPS bị lệch)</span>
                          </div>
                        </c:if>
                      </c:when>
                      <c:when test="${b.bookingStatus == 'SEARCHING_CAREGIVER'}">
                        <span class="text-amber-700 font-medium">
                          <i class="fa-solid fa-spinner fa-spin mr-1"></i> Đang tìm người chăm sóc đang hoạt động gần bạn
                        </span>
                      </c:when>
                      <c:when test="${b.bookingStatus == 'WAIT_CAREGIVER_ACCEPT'}">
                        <span class="text-indigo-700 font-medium">
                          Đơn đã đăng lên Danh sách đơn tương lai. Nếu tới giờ bắt đầu chưa có Điều dưỡng nhận, hệ thống sẽ tự động quét.
                        </span>
                      </c:when>
                      <c:otherwise>
                        <span class="text-slate-500">Chưa có Điều dưỡng phụ trách</span>
                      </c:otherwise>
                    </c:choose>
                  </div>
                  <c:if test="${b.bookingStatus == 'CANCELLED' && not empty b.cancelReason}">
                    <div class="text-xs text-rose-700 bg-rose-50 border border-rose-200 rounded-xl px-3 py-1.5 w-fit">
                      <i class="fa-solid fa-circle-info mr-1"></i> <strong>Lý do hủy:</strong> <c:out value="${b.cancelReason}" />
                    </div>
                  </c:if>
                  <c:if test="${not empty b.earlyCheckinReason}">
                    <div class="text-xs text-sky-900 bg-sky-50 border border-sky-200 rounded-xl px-3 py-1.5 w-fit">
                      <i class="fa-solid fa-comment-dots text-sky-600 mr-1"></i>
                      <strong>Lý do Check-in sớm:</strong> <c:out value="${b.earlyCheckinReason}" />
                    </div>
                  </c:if>
                  <c:if test="${not empty b.incidentStatus}">
                    <div class="text-xs rounded-xl px-3 py-2 border ${b.incidentStatus == 'RESOLVED' ? 'bg-emerald-50 border-emerald-200 text-emerald-900' : 'bg-amber-50 border-amber-200 text-amber-900'} space-y-0.5">
                      <div class="font-bold">
                        <i class="fa-solid ${b.incidentStatus == 'RESOLVED' ? 'fa-circle-check text-emerald-600' : 'fa-triangle-exclamation text-amber-600'} mr-1"></i>
                        ${b.incidentStatus == 'RESOLVED' ? 'Tổng đài hỗ trợ đã xử lý phản ánh' : 'Đã gửi phản ánh — Tổng đài đang tiếp nhận'}
                      </div>
                      <c:if test="${not empty b.incidentDesc}">
                        <div>Nội dung: <c:out value="${b.incidentDesc}" /></div>
                      </c:if>
                      <c:if test="${b.incidentStatus == 'RESOLVED' && not empty b.incidentReply}">
                        <div class="text-emerald-800"><strong>Phản hồi CSKH:</strong> <c:out value="${b.incidentReply}" /></div>
                      </c:if>
                    </div>
                  </c:if>
                </div>

                <div class="flex flex-col items-stretch gap-2 shrink-0">
                  <c:if test="${(b.bookingStatus == 'PENDING_PAYMENT' or b.bookingStatus == 'PENDING_FINAL_PAYMENT') and b.paymentStatus == 'UNPAID' and b.canPay}">
                    <a href="${pageContext.request.contextPath}/payment/vnpay/create?bookingId=${b.bookingId}"
                       class="px-3.5 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-xs font-semibold text-center transition">
                      <i class="fa-solid fa-credit-card mr-1"></i> Thanh toán VNPAY
                    </a>
                  </c:if>

                  <c:if test="${b.bookingStatus == 'PENDING_PAYMENT' and b.paymentStatus == 'UNPAID'}">
                    <form action="${pageContext.request.contextPath}/customer/booking" method="POST">
                      <input type="hidden" name="action" value="choose_payment" />
                      <input type="hidden" name="from" value="appointments" />
                      <input type="hidden" name="bookingId" value="${b.bookingId}" />
                      <input type="hidden" name="paymentMethod" value="PAY_LATER" />
                      <button type="submit"
                              class="w-full px-3.5 py-2 rounded-xl border border-amber-300 bg-amber-50 text-amber-800 hover:bg-amber-100 text-xs font-semibold text-center transition">
                        <i class="fa-solid fa-clock mr-1"></i> Thanh toán sau
                      </button>
                    </form>
                  </c:if>
                  <%-- Hủy đơn (action=cancel, from=appointments) mở popup chọn lý do trước khi gửi POST tới BookingController (/customer/booking) --%>
                  <c:if test="${b.bookingStatus == 'SEARCHING_CAREGIVER' || b.bookingStatus == 'WAIT_CAREGIVER_ACCEPT' || b.bookingStatus == 'CONFIRMED' || b.bookingStatus == 'PENDING_PAYMENT'}">
                    <button type="button" onclick="openCancelModal('${b.bookingId}', '${b.bookingCode}')"
                            class="w-full px-3.5 py-2 rounded-xl border border-red-200 text-red-700 hover:bg-red-50 text-xs font-semibold text-center transition">
                      <i class="fa-solid fa-xmark mr-1"></i> Hủy đơn
                    </button>
                  </c:if>

                  <c:if test="${b.bookingStatus == 'COMPLETED'}">
                    <a href="${pageContext.request.contextPath}/customer/review?bookingId=${b.bookingId}"
                       class="px-3.5 py-2 rounded-xl border border-slate-300 text-slate-700 hover:bg-slate-50 text-xs font-semibold transition">
                      <i class="fa-solid fa-star mr-1"></i> Đánh giá
                    </a>
                  </c:if>

                  <c:if test="${(b.bookingStatus == 'IN_PROGRESS' || b.bookingStatus == 'WAIT_REPORT' || b.bookingStatus == 'PENDING_FINAL_PAYMENT' || b.bookingStatus == 'READY_TO_CHECKOUT' || b.bookingStatus == 'COMPLETED') && (b.incidentStatus != 'OPEN' && b.incidentStatus != 'IN_PROGRESS')}">
                    <button type="button" onclick="openIncidentModal('${b.bookingId}', '${b.bookingCode}', '${b.bookingStatus}')"
                            class="px-3.5 py-2 rounded-xl border border-rose-300 bg-rose-50 hover:bg-rose-100 text-rose-800 text-xs font-bold transition">
                      <i class="fa-solid fa-triangle-exclamation mr-1"></i> Báo cáo sự cố
                    </button>
                  </c:if>
                </div>
              </div>
            </c:forEach>
          </div>
        </c:otherwise>
      </c:choose>
    </div>
  </main>

  <div id="reportIncidentModal" class="fixed inset-0 z-50 hidden bg-slate-900/50 backdrop-blur-sm flex items-center justify-center p-4">
    <div class="bg-white rounded-3xl border border-slate-200 shadow-2xl w-full max-w-md p-6 space-y-4">
      <div class="flex items-center justify-between border-b border-slate-100 pb-3">
        <h3 class="text-base font-bold text-slate-900">Báo cáo sự cố đơn <span id="incidentModalCode" class="text-rose-600"></span></h3>
        <button type="button" onclick="closeIncidentModal()" class="text-slate-400 hover:text-slate-700 text-lg">&times;</button>
      </div>
      <form action="${pageContext.request.contextPath}/customer/report-incident" method="POST" onsubmit="return submitIncidentModal(event)" class="space-y-4">
        <input type="hidden" id="incidentModalBookingId" name="bookingId" value="" />
        <div class="space-y-2 text-sm text-slate-700">
          <p class="font-semibold text-slate-800">Chọn vấn đề bạn đang gặp:</p>
          <label class="flex items-center gap-2.5 p-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 cursor-pointer">
            <input type="radio" name="issueCategory" value="NOT_ARRIVED_CHECKIN" class="text-rose-600" />
            <span>Điều dưỡng báo đã tới nhưng thực tế chưa thấy đến</span>
          </label>
          <label class="flex items-center gap-2.5 p-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 cursor-pointer">
            <input type="radio" name="issueCategory" value="NOT_ARRIVED_CHECKOUT" class="text-rose-600" />
            <span>Điều dưỡng báo đã xong nhưng chưa hoàn tất công việc</span>
          </label>
          <label class="flex items-center gap-2.5 p-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 cursor-pointer">
            <input type="radio" name="issueCategory" value="OTHER" class="text-rose-600" />
            <span>Sự cố khác trong quá trình chăm sóc</span>
          </label>
        </div>
        <div>
          <label for="incidentDetailsInput" class="block text-xs font-semibold text-slate-600 mb-1">Ghi chú thêm (nếu có)</label>
          <textarea id="incidentDetailsInput" name="details" rows="3" maxlength="500"
                    placeholder="VD: Đã qua giờ hẹn 20 phút vẫn chưa thấy điều dưỡng tới nhà..."
                    class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:ring-2 focus:ring-rose-500 focus:border-rose-500"></textarea>
        </div>
        <div class="flex justify-end gap-2 pt-2">
          <button type="button" onclick="closeIncidentModal()" class="px-4 py-2 rounded-xl border border-slate-300 text-slate-700 text-sm font-semibold hover:bg-slate-50">Đóng</button>
          <button type="submit" class="px-4 py-2 rounded-xl bg-rose-600 hover:bg-rose-700 text-white text-sm font-bold">Gửi phản ánh</button>
        </div>
      </form>
    </div>
  </div>
  <div id="cancelBookingModal" class="fixed inset-0 z-50 hidden bg-slate-900/50 backdrop-blur-sm flex items-center justify-center p-4">
    <div class="bg-white rounded-3xl border border-slate-200 shadow-2xl w-full max-w-md p-6 space-y-4">
      <div class="flex items-center justify-between border-b border-slate-100 pb-3">
        <h3 class="text-base font-bold text-slate-900">Xác nhận hủy đơn <span id="cancelModalCode" class="text-brand-600"></span></h3>
        <button type="button" onclick="closeCancelModal()" class="text-slate-400 hover:text-slate-700 text-lg">&times;</button>
      </div>
      <form action="${pageContext.request.contextPath}/customer/booking" method="POST" onsubmit="return submitCancelModal(event)" class="space-y-4">
        <input type="hidden" name="action" value="cancel" />
        <input type="hidden" name="from" value="appointments" />
        <input type="hidden" id="cancelModalBookingId" name="bookingId" value="" />
        <input type="hidden" id="cancelModalReason" name="reason" value="" />
        <div class="space-y-2 text-sm text-slate-700">
          <p class="font-semibold text-slate-800">Vui lòng chọn lý do hủy:</p>
          <label class="flex items-center gap-2.5 p-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 cursor-pointer">
            <input type="radio" name="cancelReasonRadio" value="Thay đổi lịch trình cá nhân" onchange="toggleOtherCancelReason()" class="text-brand-600" />
            <span>Thay đổi lịch trình cá nhân</span>
          </label>
          <label class="flex items-center gap-2.5 p-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 cursor-pointer">
            <input type="radio" name="cancelReasonRadio" value="Đặt nhầm dịch vụ hoặc thời gian" onchange="toggleOtherCancelReason()" class="text-brand-600" />
            <span>Đặt nhầm dịch vụ hoặc thời gian</span>
          </label>
          <label class="flex items-center gap-2.5 p-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 cursor-pointer">
            <input type="radio" name="cancelReasonRadio" value="Không còn nhu cầu sử dụng dịch vụ" onchange="toggleOtherCancelReason()" class="text-brand-600" />
            <span>Không còn nhu cầu sử dụng dịch vụ</span>
          </label>
          <label class="flex items-center gap-2.5 p-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 cursor-pointer">
            <input type="radio" name="cancelReasonRadio" value="OTHER" onchange="toggleOtherCancelReason()" class="text-brand-600" />
            <span>Khác</span>
          </label>
        </div>
        <div id="otherCancelReasonWrap" class="hidden">
          <textarea id="otherCancelReasonInput" rows="3" maxlength="255" placeholder="Điền lý do hủy khác..."
                    class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500"></textarea>
        </div>
        <div class="flex justify-end gap-2 pt-2">
          <button type="button" onclick="closeCancelModal()" class="px-4 py-2 rounded-xl border border-slate-300 text-slate-700 text-sm font-semibold hover:bg-slate-50">Đóng</button>
          <button type="submit" class="px-4 py-2 rounded-xl bg-red-600 hover:bg-red-700 text-white text-sm font-semibold">Xác nhận hủy</button>
        </div>
      </form>
    </div>
  </div>
  <script>
    function filterAppointments(status, btn) {
      document.querySelectorAll('.appt-tab').forEach(b => {
        b.className = 'appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition text-slate-600 hover:text-slate-900';
      });
      btn.className = 'appt-tab px-3.5 py-2 rounded-xl text-xs sm:text-sm font-bold transition bg-white text-brand-700 shadow-sm';
      const waitingSet = ['PENDING_PAYMENT', 'SEARCHING_CAREGIVER', 'WAIT_CAREGIVER_ACCEPT'];
      const inProgressSet = ['IN_PROGRESS', 'WAIT_REPORT', 'PENDING_FINAL_PAYMENT', 'READY_TO_CHECKOUT'];
      const confirmedSet = ['CONFIRMED', 'WAIT_REPLACEMENT_CONFIRM', 'CHECKIN_PENDING_OVERRIDE'];
      document.querySelectorAll('.appt-card').forEach(card => {
        const s = card.dataset.status;
        let show = status === 'ALL' || s === status;
        if (status === 'WAITING') show = waitingSet.includes(s);
        if (status === 'IN_PROGRESS') show = inProgressSet.includes(s);
        if (status === 'CONFIRMED') show = confirmedSet.includes(s);
        if (status === 'NOTIFICATIONS') show = (s === 'CANCELLED');
        card.style.display = show ? '' : 'none';
      });
    }
    function openCancelModal(bookingId, bookingCode) {
      document.getElementById('cancelModalBookingId').value = bookingId;
      document.getElementById('cancelModalCode').textContent = bookingCode || '';
      document.querySelectorAll('input[name="cancelReasonRadio"]').forEach(r => r.checked = false);
      const otherWrap = document.getElementById('otherCancelReasonWrap');
      const otherInput = document.getElementById('otherCancelReasonInput');
      if (otherWrap) otherWrap.classList.add('hidden');
      if (otherInput) otherInput.value = '';
      document.getElementById('cancelBookingModal').classList.remove('hidden');
    }
    function closeCancelModal() {
      document.getElementById('cancelBookingModal').classList.add('hidden');
    }
    function toggleOtherCancelReason() {
      const selected = document.querySelector('input[name="cancelReasonRadio"]:checked');
      const isOther = selected && selected.value === 'OTHER';
      document.getElementById('otherCancelReasonWrap').classList.toggle('hidden', !isOther);
    }
    function submitCancelModal(e) {
      const selected = document.querySelector('input[name="cancelReasonRadio"]:checked');
      if (!selected) {
        e.preventDefault();
        alert('Vui lòng chọn lý do hủy đơn.');
        return false;
      }
      let reason = selected.value;
      if (reason === 'OTHER') {
        const otherVal = (document.getElementById('otherCancelReasonInput').value || '').trim();
        if (!otherVal) {
          e.preventDefault();
          alert('Vui lòng điền lý do hủy khác.');
          return false;
        }
        reason = otherVal;
      }
      document.getElementById('cancelModalReason').value = reason;
      return true;
    }
    function openIncidentModal(bookingId, bookingCode, bookingStatus) {
      document.getElementById('incidentModalBookingId').value = bookingId;
      document.getElementById('incidentModalCode').textContent = bookingCode || '';
      document.getElementById('incidentDetailsInput').value = '';
      const defVal = bookingStatus === 'COMPLETED' ? 'NOT_ARRIVED_CHECKOUT' : 'NOT_ARRIVED_CHECKIN';
      document.querySelectorAll('input[name="issueCategory"]').forEach(r => {
        r.checked = (r.value === defVal);
      });
      document.getElementById('reportIncidentModal').classList.remove('hidden');
    }
    function closeIncidentModal() {
      document.getElementById('reportIncidentModal').classList.add('hidden');
    }
    function submitIncidentModal(e) {
      const selected = document.querySelector('input[name="issueCategory"]:checked');
      if (!selected) {
        e.preventDefault();
        alert('Vui lòng chọn loại sự cố.');
        return false;
      }
      const details = (document.getElementById('incidentDetailsInput').value || '').trim();
      if (selected.value === 'OTHER' && details.length < 5) {
        e.preventDefault();
        alert('Vui lòng nhập mô tả ngắn cho sự cố khác (tối thiểu 5 ký tự).');
        return false;
      }
      return true;
    }
    document.addEventListener('DOMContentLoaded', () => {
      if (new URLSearchParams(window.location.search).get('tab') === 'NOTIFICATIONS') {
        document.querySelectorAll('.appt-card').forEach(card => {
          const s = card.dataset.status;
          card.style.display = (s === 'CANCELLED') ? '' : 'none';
        });
      }
    });
  </script>
  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
