<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN" />
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-7xl w-full mx-auto px-4 py-8 space-y-6">
    <div>
      <h1 class="text-2xl font-extrabold text-slate-900">Xử lý sự cố thanh toán, hủy lịch &amp; Check-in/Check-out</h1>
      <p class="text-sm text-slate-500">Quản lý hoàn tiền đơn hủy và tiếp nhận báo cáo sự cố Check-in / Check-out từ khách hàng.</p>
    </div>

    <c:if test="${param.resolved == '1'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Đã đánh dấu xử lý hoàn tiền ngoài thành công!
      </div>
    </c:if>
    <c:if test="${param.ticketResolved == '1'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Đã phản hồi và đóng sự cố Check-in / Check-out cho khách hàng!
      </div>
    </c:if>
    <c:if test="${not empty param.error}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm text-rose-800 font-medium">
        <i class="fa-solid fa-triangle-exclamation mr-1.5"></i> Không tìm thấy yêu cầu hoặc trạng thái đã thay đổi trước đó.
      </div>
    </c:if>

    <c:set var="pendingRefundCount" value="0" />
    <c:forEach var="inc" items="${incidents}">
      <c:if test="${inc.paymentStatus == 'REFUND_REQUIRED' || inc.paymentStatus == 'PAID'}">
        <c:set var="pendingRefundCount" value="${pendingRefundCount + 1}" />
      </c:if>
    </c:forEach>
    <c:set var="openTicketsCount" value="0" />
    <c:forEach var="tk" items="${evvTickets}">
      <c:if test="${tk.status != 'RESOLVED'}">
        <c:set var="openTicketsCount" value="${openTicketsCount + 1}" />
      </c:if>
    </c:forEach>

    <!-- Tabs -->
    <div class="flex flex-wrap gap-2 bg-slate-200/70 p-1.5 rounded-2xl w-fit">
      <button type="button" data-tab="pending" onclick="switchIncidentTab('pending', this)" class="inc-tab px-4 py-2 rounded-xl text-sm font-bold transition bg-white text-brand-700 shadow-sm">
        <i class="fa-solid fa-circle-exclamation mr-1.5"></i> Xử lý sự cố hoàn tiền
        <c:if test="${pendingRefundCount > 0}">
          <span class="ml-1.5 px-2 py-0.5 rounded-full bg-rose-600 text-white text-xs">${pendingRefundCount}</span>
        </c:if>
      </button>
      <button type="button" data-tab="tickets" onclick="switchIncidentTab('tickets', this)" class="inc-tab px-4 py-2 rounded-xl text-sm font-bold transition text-slate-600 hover:text-slate-900">
        <i class="fa-solid fa-user-clock mr-1.5"></i> Sự cố Check-in / Check-out
        <c:if test="${openTicketsCount > 0}">
          <span class="ml-1.5 px-2 py-0.5 rounded-full bg-rose-600 text-white text-xs">${openTicketsCount}</span>
        </c:if>
      </button>
      <button type="button" data-tab="resolved" onclick="switchIncidentTab('resolved', this)" class="inc-tab px-4 py-2 rounded-xl text-sm font-bold transition text-slate-600 hover:text-slate-900">
        <i class="fa-solid fa-check-double mr-1.5"></i> Đã xử lý hoàn tiền
      </button>
    </div>

    <!-- Khu 1: Hoàn tiền hủy lịch (Luồng cũ) -->
    <div id="refundIncidentsPanel" class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm">
      <c:choose>
        <c:when test="${empty incidents}">
          <div class="text-center py-12 text-slate-500">
            <i class="fa-regular fa-circle-check text-4xl text-slate-300 mb-3"></i>
            <p class="font-semibold text-slate-700">Chưa có đơn booking đã thanh toán trước nào bị hủy</p>
          </div>
        </c:when>
        <c:otherwise>
          <div class="space-y-4">
            <c:forEach var="inc" items="${incidents}">
              <div data-payment-status="${inc.paymentStatus}" class="inc-card rounded-2xl border border-slate-200 p-5 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
                <div class="space-y-1.5 flex-1">
                  <div class="flex flex-wrap items-center gap-2">
                    <span class="font-mono text-xs font-bold px-2.5 py-1 rounded-lg bg-slate-100 text-slate-700">#${inc.bookingCode}</span>
                    <span class="text-xs font-semibold px-2.5 py-1 rounded-full bg-rose-100 text-rose-700">Đã hủy</span>
                    <c:choose>
                      <c:when test="${inc.paymentStatus == 'REFUND_REQUIRED' || inc.paymentStatus == 'PAID'}">
                        <span class="text-xs font-semibold px-2.5 py-1 rounded-full bg-amber-100 text-amber-800">Đã thanh toán - Chờ hoàn tiền ngoài</span>
                      </c:when>
                      <c:otherwise>
                        <span class="text-xs font-semibold px-2.5 py-1 rounded-full bg-emerald-100 text-emerald-800">Đã hoàn tiền ngoài hệ thống</span>
                      </c:otherwise>
                    </c:choose>
                  </div>
                  <h3 class="text-base font-bold text-slate-900">${inc.serviceName}</h3>
                  <div class="text-sm text-slate-600 flex flex-wrap gap-x-5 gap-y-1">
                    <span><i class="fa-solid fa-user mr-1 text-slate-400"></i> ${inc.customerName} (${inc.customerPhone})</span>
                    <span><i class="fa-solid fa-money-bill-wave mr-1 text-slate-400"></i> Tổng tiền: <strong><fmt:formatNumber value="${inc.totalAmount}" type="number" maxFractionDigits="0" /> VNĐ</strong></span>
                  </div>
                  <div class="text-xs text-slate-500">
                    <span><strong>Lý do hủy:</strong> <c:out value="${not empty inc.cancelReasonDisplay ? inc.cancelReasonDisplay : (not empty inc.cancelReason ? inc.cancelReason : 'Không có')}" /></span>
                    <span class="ml-4"><strong>Thời gian hủy:</strong> <c:choose><c:when test="${not empty inc.cancelledAt}"><fmt:formatDate value="${inc.cancelledAt}" pattern="HH:mm dd/MM/yyyy" /></c:when><c:otherwise>--</c:otherwise></c:choose></span>
                  </div>
                </div>

                <c:if test="${inc.paymentStatus == 'REFUND_REQUIRED' || inc.paymentStatus == 'PAID'}">
                  <%-- Gửi yêu cầu xác nhận đã hoàn tiền ngoài (action=resolve) lên StaffViewController qua POST /staff/incidents --%>
                  <form action="${pageContext.request.contextPath}/staff/incidents" method="POST" class="shrink-0">
                    <input type="hidden" name="action" value="resolve" />
                    <input type="hidden" name="bookingId" value="${inc.bookingId}" />
                    <button type="submit" class="px-4 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-bold shadow-sm transition">
                      <i class="fa-solid fa-check mr-1.5"></i> Đánh dấu đã hoàn tiền ngoài
                    </button>
                  </form>
                </c:if>
              </div>
            </c:forEach>
          </div>
        </c:otherwise>
      </c:choose>
    </div>

    <!-- Khu 2: Sự cố Check-in / Check-out & Khiếu nại từ Khách hàng -->
    <div id="evvTicketsPanel" class="hidden bg-white rounded-3xl border border-slate-200 p-6 shadow-sm">
      <c:choose>
        <c:when test="${empty evvTickets}">
          <div class="text-center py-12 text-slate-500">
            <i class="fa-regular fa-circle-check text-4xl text-slate-300 mb-3"></i>
            <p class="font-semibold text-slate-700">Chưa có báo cáo sự cố Check-in / Check-out nào</p>
          </div>
        </c:when>
        <c:otherwise>
          <div class="space-y-4">
            <c:forEach var="t" items="${evvTickets}">
              <div class="rounded-2xl border ${t.status == 'RESOLVED' ? 'border-slate-200 bg-slate-50/60' : 'border-rose-200 bg-white'} p-5 space-y-3">
                <div class="flex flex-wrap items-start justify-between gap-3">
                  <div class="space-y-1">
                    <div class="flex flex-wrap items-center gap-2">
                      <c:if test="${not empty t.bookingCode}">
                        <span class="font-mono text-xs font-bold px-2.5 py-1 rounded-lg bg-slate-100 text-slate-800">#<c:out value="${t.bookingCode}" /></span>
                      </c:if>
                      <span class="text-xs font-bold px-2.5 py-1 rounded-full ${t.status == 'RESOLVED' ? 'bg-emerald-100 text-emerald-800' : 'bg-rose-100 text-rose-800'}">
                        ${t.status == 'RESOLVED' ? 'Đã xử lý' : 'Chờ xử lý'}
                      </span>
                      <span class="text-xs font-semibold px-2.5 py-1 rounded-full bg-amber-50 border border-amber-200 text-amber-800">
                        ${t.ticketType == 'EVV_MISMATCH' ? 'Check-in / Check-out bất thường' : 'Sự cố trong ca'}
                      </span>
                      <c:if test="${not empty t.bookingStatusDisplay}">
                        <span class="text-xs font-semibold px-2.5 py-1 rounded-full bg-slate-100 text-slate-700">Trạng thái đơn: <c:out value="${t.bookingStatusDisplay}" /></span>
                      </c:if>
                    </div>
                    <h3 class="text-base font-bold text-slate-900">
                      <c:out value="${not empty t.serviceName ? t.serviceName : 'Đơn chăm sóc'}" />
                      <c:if test="${not empty t.recipientName}"> — <span class="text-brand-700"><c:out value="${t.recipientName}" /></span></c:if>
                    </h3>
                  </div>

                  <div class="flex flex-wrap items-center gap-2">
                    <span class="text-xs text-slate-500"><fmt:formatDate value="${t.createdAt}" pattern="HH:mm dd/MM/yyyy" /></span>
                    <c:if test="${t.status != 'RESOLVED' && not empty t.bookingCode && (t.bookingStatus == 'CONFIRMED' || t.bookingStatus == 'IN_PROGRESS' || t.bookingStatus == 'SEARCHING_CAREGIVER' || t.bookingStatus == 'WAIT_CAREGIVER_ACCEPT' || t.bookingStatus == 'WAIT_REPLACEMENT_CONFIRM' || t.bookingStatus == 'CHECKIN_PENDING_OVERRIDE')}">
                      <a href="${pageContext.request.contextPath}/staff/dispatch?q=${t.bookingCode}"
                         class="px-3 py-1.5 rounded-xl bg-amber-50 hover:bg-amber-100 border border-amber-300 text-amber-900 text-xs font-bold transition inline-flex items-center gap-1">
                        <i class="fa-solid fa-people-arrows"></i> Điều phối đổi người
                      </a>
                    </c:if>
                  </div>
                </div>

                <div class="rounded-xl bg-rose-50/70 border border-rose-200/80 px-3.5 py-2.5 text-sm text-rose-950 font-medium">
                  <i class="fa-solid fa-comment-medical text-rose-600 mr-1.5"></i>
                  <c:out value="${t.description}" />
                </div>

                <div class="text-xs text-slate-600 flex flex-wrap gap-x-6 gap-y-1">
                  <span><i class="fa-solid fa-user text-slate-400 mr-1"></i> Khách: <strong><c:out value="${t.customerName}" /></strong> (<c:out value="${t.customerPhone}" />)</span>
                  <c:if test="${not empty t.caregiverName}">
                    <span><i class="fa-solid fa-user-nurse text-slate-400 mr-1"></i> Điều dưỡng: <strong><c:out value="${t.caregiverName}" /></strong> (<c:out value="${t.caregiverPhone}" />)</span>
                  </c:if>
                  <c:if test="${not empty t.checkinTime}">
                    <span>
                      <i class="fa-solid fa-clock text-slate-400 mr-1"></i>
                      Check-in: <fmt:formatDate value="${t.checkinTime}" pattern="HH:mm dd/MM" />
                      <c:if test="${not empty t.checkinMethodDisplay}">(<c:out value="${t.checkinMethodDisplay}" />)</c:if>
                    </span>
                  </c:if>
                  <c:if test="${not empty t.checkoutTime}">
                    <span>Check-out: <fmt:formatDate value="${t.checkoutTime}" pattern="HH:mm dd/MM" /></span>
                  </c:if>
                </div>

                <c:if test="${not empty t.earlyCheckinReason}">
                  <div class="rounded-xl bg-sky-50 border border-sky-200 px-3 py-2 text-xs text-sky-900">
                    <i class="fa-solid fa-comment-dots text-sky-600 mr-1"></i>
                    <strong>Lý do Check-in sớm ĐD đã ghi:</strong> <c:out value="${t.earlyCheckinReason}" />
                  </div>
                </c:if>

                <c:choose>
                  <c:when test="${t.status == 'RESOLVED'}">
                    <div class="rounded-xl bg-emerald-50 border border-emerald-200 px-3.5 py-2.5 text-xs text-emerald-900">
                      <strong>Phản hồi đã gửi khách (${not empty t.staffName ? t.staffName : 'CSKH'}):</strong>
                      <c:out value="${t.staffReply}" />
                    </div>
                  </c:when>
                  <c:otherwise>
                    <form action="${pageContext.request.contextPath}/staff/incidents" method="POST" class="flex flex-col sm:flex-row gap-2.5 pt-1">
                      <input type="hidden" name="action" value="resolve_ticket" />
                      <input type="hidden" name="ticketId" value="${t.ticketId}" />
                      <input type="text" name="staffReply" maxlength="500"
                             placeholder="Nhập ghi chú xử lý / phản hồi gửi cho khách hàng..."
                             class="flex-1 rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
                      <button type="submit"
                              class="px-4 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-bold shadow-sm transition shrink-0">
                        <i class="fa-solid fa-check mr-1"></i> Đánh dấu đã xử lý
                      </button>
                    </form>
                  </c:otherwise>
                </c:choose>
              </div>
            </c:forEach>
          </div>
        </c:otherwise>
      </c:choose>
    </div>
  </main>

  <script>
    function switchIncidentTab(tab, btn) {
      document.querySelectorAll('.inc-tab').forEach(b => {
        b.className = 'inc-tab px-4 py-2 rounded-xl text-sm font-bold transition text-slate-600 hover:text-slate-900';
      });
      if (btn) {
        btn.className = 'inc-tab px-4 py-2 rounded-xl text-sm font-bold transition bg-white text-brand-700 shadow-sm';
      }
      const refundPanel = document.getElementById('refundIncidentsPanel');
      const ticketsPanel = document.getElementById('evvTicketsPanel');
      if (tab === 'tickets') {
        if (refundPanel) refundPanel.classList.add('hidden');
        if (ticketsPanel) ticketsPanel.classList.remove('hidden');
        return;
      }
      if (ticketsPanel) ticketsPanel.classList.add('hidden');
      if (refundPanel) refundPanel.classList.remove('hidden');
      document.querySelectorAll('.inc-card').forEach(card => {
        const ps = card.dataset.paymentStatus;
        const show = (tab === 'pending') ? (ps === 'REFUND_REQUIRED' || ps === 'PAID') : (ps === 'REFUNDED_EXTERNAL');
        card.style.display = show ? '' : 'none';
      });
    }
    document.addEventListener('DOMContentLoaded', () => {
      const requestedTab = new URLSearchParams(window.location.search).get('tab');
      const targetTab = requestedTab === 'tickets' ? 'tickets' : 'pending';
      const targetBtn = document.querySelector('.inc-tab[data-tab="' + targetTab + '"]') || document.querySelector('.inc-tab');
      if (targetBtn) switchIncidentTab(targetTab, targetBtn);
    });
  </script>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
