<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-7xl w-full mx-auto px-4 py-8 space-y-6">
    <div>
      <h1 class="text-2xl font-extrabold text-slate-900">Xử lý sự cố thanh toán &amp; hủy lịch</h1>
      <p class="text-sm text-slate-500">Danh sách các đơn booking đã thanh toán trước nhưng bị khách hàng hủy.</p>
    </div>

    <c:if test="${param.resolved == '1'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Đã đánh dấu xử lý sự cố thành công!
      </div>
    </c:if>

    <!-- 2 Mini Tabs -->
    <div class="flex flex-wrap gap-2 bg-slate-200/70 p-1.5 rounded-2xl w-fit">
      <button type="button" onclick="switchIncidentTab('pending', this)" class="inc-tab px-4 py-2 rounded-xl text-sm font-bold transition bg-white text-brand-700 shadow-sm">
        <i class="fa-solid fa-circle-exclamation mr-1.5"></i> Xử lý sự cố
      </button>
      <button type="button" onclick="switchIncidentTab('resolved', this)" class="inc-tab px-4 py-2 rounded-xl text-sm font-bold transition text-slate-600 hover:text-slate-900">
        <i class="fa-solid fa-check-double mr-1.5"></i> Đã xử lý
      </button>
    </div>

    <div class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm">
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
                    <span class="text-xs font-semibold px-2.5 py-1 rounded-full bg-rose-100 text-rose-700">CANCELLED</span>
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
                    <span><i class="fa-solid fa-money-bill-wave mr-1 text-slate-400"></i> Tổng tiền: <strong>${inc.totalAmount} VNĐ</strong></span>
                    <span><i class="fa-solid fa-rotate-left mr-1 text-slate-400"></i> Đã thu cổng TT: <strong>${inc.gatewayPaid} VNĐ</strong></span>
                  </div>
                  <div class="text-xs text-slate-500">
                    <span><strong>Lý do hủy:</strong> ${not empty inc.cancelReason ? inc.cancelReason : 'Không có'}</span>
                    <span class="ml-4"><strong>Thời gian hủy:</strong> ${inc.cancelledAt}</span>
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
  </main>

  <script>
    function switchIncidentTab(tab, btn) {
      document.querySelectorAll('.inc-tab').forEach(b => {
        b.className = 'inc-tab px-4 py-2 rounded-xl text-sm font-bold transition text-slate-600 hover:text-slate-900';
      });
      btn.className = 'inc-tab px-4 py-2 rounded-xl text-sm font-bold transition bg-white text-brand-700 shadow-sm';

      document.querySelectorAll('.inc-card').forEach(card => {
        const ps = card.dataset.paymentStatus;
        const show = (tab === 'pending') ? (ps === 'REFUND_REQUIRED' || ps === 'PAID') : (ps === 'REFUNDED_EXTERNAL');
        card.style.display = show ? '' : 'none';
      });
    }
    document.addEventListener('DOMContentLoaded', () => {
      const firstBtn = document.querySelector('.inc-tab');
      if (firstBtn) switchIncidentTab('pending', firstBtn);
    });
  </script>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
