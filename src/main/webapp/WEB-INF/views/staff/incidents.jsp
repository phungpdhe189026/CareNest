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
      <h1 class="text-2xl font-extrabold text-slate-900">Xử lý khiếu nại &amp; sự cố hoàn tiền</h1>
      <p class="text-sm text-slate-500">Quản lý hoàn tiền đơn hủy và tiếp nhận, xử lý khiếu nại Check-in / Check-out hoặc sự cố trong ca từ khách hàng.</p>
    </div>

    <c:if test="${param.resolved == '1'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i> Đã đánh dấu xử lý hoàn tiền ngoài thành công!
      </div>
    </c:if>
    <c:if test="${param.ticketResolved == '1'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm text-emerald-800 font-medium">
        <i class="fa-solid fa-circle-check mr-1.5"></i>
        <c:choose>
          <c:when test="${param.violationRecorded == '1'}">
            Đã đóng khiếu nại và ghi nhận vi phạm cho điều dưỡng thành công (hệ thống đã tự động áp dụng mức phạt bậc thang &amp; gửi thông báo)!
          </c:when>
          <c:otherwise>
            Đã phản hồi và đóng khiếu nại cho khách hàng!
          </c:otherwise>
        </c:choose>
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
    <c:set var="resolvedTicketsCount" value="0" />
    <c:forEach var="tk" items="${evvTickets}">
      <c:choose>
        <c:when test="${tk.status == 'RESOLVED'}">
          <c:set var="resolvedTicketsCount" value="${resolvedTicketsCount + 1}" />
        </c:when>
        <c:otherwise>
          <c:set var="openTicketsCount" value="${openTicketsCount + 1}" />
        </c:otherwise>
      </c:choose>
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
        <i class="fa-solid fa-gavel mr-1.5"></i> Xử lý khiếu nại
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
          <div id="ticketFilterEmpty" class="hidden text-center py-10 text-slate-400 text-sm font-medium">
            Không có khiếu nại nào khớp với trạng thái đã chọn.
          </div>
        </c:otherwise>
      </c:choose>
    </div>

    <!-- Khu 2: Xử lý khiếu nại từ Khách hàng -->
    <div id="evvTicketsPanel" class="hidden bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-5">
      <div class="flex flex-wrap items-center justify-between gap-3 pb-4 border-b border-slate-100">
        <div class="flex flex-wrap items-center gap-2">
          <span class="text-xs font-bold text-slate-500 mr-1">Trạng thái:</span>
          <button type="button" data-filter="ALL" onclick="setTicketStatusFilter('ALL', this)"
                  class="tk-filter-btn px-3.5 py-1.5 rounded-xl text-xs font-bold border transition bg-slate-900 text-white border-slate-900">
            Tất cả (${openTicketsCount + resolvedTicketsCount})
          </button>
          <button type="button" data-filter="PENDING" onclick="setTicketStatusFilter('PENDING', this)"
                  class="tk-filter-btn px-3.5 py-1.5 rounded-xl text-xs font-bold border transition bg-slate-50 text-slate-700 border-slate-200 hover:bg-rose-50 hover:text-rose-700">
            Chưa xử lý (${openTicketsCount})
          </button>
          <button type="button" data-filter="RESOLVED" onclick="setTicketStatusFilter('RESOLVED', this)"
                  class="tk-filter-btn px-3.5 py-1.5 rounded-xl text-xs font-bold border transition bg-slate-50 text-slate-700 border-slate-200 hover:bg-emerald-50 hover:text-emerald-700">
            Đã xử lý (${resolvedTicketsCount})
          </button>
        </div>

        <div class="flex items-center gap-2">
          <label for="ticketSortSelect" class="text-xs font-bold text-slate-500">Sắp xếp:</label>
          <select id="ticketSortSelect" onchange="applyTicketFilterAndSort()"
                  class="rounded-xl border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700">
            <option value="PENDING_FIRST">Chưa xử lý lên đầu</option>
            <option value="RESOLVED_FIRST">Đã xử lý lên đầu</option>
            <option value="NEWEST">Mới nhất trước</option>
            <option value="OLDEST">Cũ nhất trước</option>
          </select>
        </div>
      </div>

      <c:choose>
        <c:when test="${empty evvTickets}">
          <div class="text-center py-12 text-slate-500">
            <i class="fa-regular fa-circle-check text-4xl text-slate-300 mb-3"></i>
            <p class="font-semibold text-slate-700">Chưa có khiếu nại nào từ khách hàng</p>
          </div>
        </c:when>
        <c:otherwise>
          <div id="ticketListContainer" class="space-y-4">
            <c:forEach var="t" items="${evvTickets}">
              <div data-ticket-status="${t.status == 'RESOLVED' ? 'RESOLVED' : 'PENDING'}"
                   data-created-ms="${not empty t.createdAt ? t.createdAt.time : 0}"
                   class="ticket-card rounded-2xl border ${t.status == 'RESOLVED' ? 'border-slate-200 bg-slate-50/60' : 'border-rose-200 bg-white'} p-5 space-y-3">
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
                    <div class="rounded-xl bg-emerald-50 border border-emerald-200 px-3.5 py-2.5 text-xs text-emerald-900 space-y-1">
                      <div>
                        <strong>Phản hồi đã gửi khách (${not empty t.staffName ? t.staffName : 'CSKH'}):</strong>
                        <c:out value="${t.staffReply}" />
                      </div>
                      <c:if test="${not empty t.violationActionLabel}">
                        <div class="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-rose-100 text-rose-800 font-bold text-[11px]">
                          <i class="fa-solid fa-gavel"></i> Đã xử phạt điều dưỡng: <c:out value="${t.violationActionLabel}" />
                        </div>
                      </c:if>
                    </div>
                  </c:when>
                  <c:otherwise>
                    <form action="${pageContext.request.contextPath}/staff/incidents" method="POST" class="space-y-3 pt-2 border-t border-slate-100">
                      <input type="hidden" name="action" value="resolve_ticket" />
                      <input type="hidden" name="ticketId" value="${t.ticketId}" />

                      <c:if test="${not empty t.caregiverId}">
                        <div class="rounded-2xl bg-slate-50 border border-slate-200 p-3.5 space-y-2.5">
                          <div class="text-xs font-bold text-slate-700">
                            <i class="fa-solid fa-scale-balanced text-brand-600 mr-1"></i> Kết luận xử lý đối với điều dưỡng (<c:out value="${t.caregiverName}" />):
                          </div>
                          <div class="flex flex-wrap gap-4 text-xs font-semibold text-slate-700">
                            <label class="inline-flex items-center gap-1.5 cursor-pointer">
                              <input type="radio" name="penaltyDecision" value="NONE" checked
                                     onchange="togglePenaltyBox(${t.ticketId}, false)" class="text-brand-600" />
                              <span>Không xử phạt ĐD </span>
                            </label>
                            <label class="inline-flex items-center gap-1.5 cursor-pointer text-rose-700">
                              <input type="radio" name="penaltyDecision" value="RECORD"
                                     onchange="togglePenaltyBox(${t.ticketId}, true)" class="text-rose-600" />
                              <span>Ghi nhận vi phạm cho điều dưỡng</span>
                            </label>
                          </div>

                          <div id="penaltyBox-${t.ticketId}" class="hidden grid grid-cols-1 sm:grid-cols-3 gap-2.5 pt-1">
                            <div>
                              <label class="block text-[11px] font-semibold text-slate-600 mb-1">Loại vi phạm</label>
                              <select name="violationType" class="w-full rounded-xl border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium">
                                <option value="FAKE_EVV" ${t.ticketType == 'EVV_MISMATCH' ? 'selected' : ''}>Gian lận Check-in / Check-out </option>
                                <option value="NO_SHOW">Bỏ ca / Không đến </option>
                                <option value="CUSTOMER_COMPLAINT" ${t.ticketType != 'EVV_MISMATCH' ? 'selected' : ''}>Thái độ / Quy trình kém</option>
                              </select>
                            </div>
                            <div>
                              <label class="block text-[11px] font-semibold text-slate-600 mb-1">Mức xử lý </label>
                              <select name="actionTaken" onchange="toggleSuspendDays(${t.ticketId}, this.value)"
                                      class="w-full rounded-xl border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium">
                                <option value="WARNING">Cảnh cáo</option>
                                <option value="TEMP_SUSPEND">Tạm đình chỉ nhận ca</option>
                                <option value="PERMANENT_BLOCK">Khóa tài khoản vĩnh viễn</option>
                              </select>
                            </div>
                            <div id="suspendDaysWrap-${t.ticketId}" class="hidden">
                              <label class="block text-[11px] font-semibold text-slate-600 mb-1">Số ngày đình chỉ</label>
                              <input type="number" name="suspendDays" value="7" min="1" max="365"
                                     class="w-full rounded-xl border border-slate-300 bg-white px-3 py-1.5 text-xs" />
                            </div>
                            <div class="sm:col-span-3">
                              <input type="text" name="violationReason" maxlength="400"
                                     placeholder="Ghi chú biên bản vi phạm (để trống sẽ lấy theo nội dung phản hồi bên dưới)..."
                                     class="w-full rounded-xl border border-rose-200 bg-white px-3 py-1.5 text-xs" />
                            </div>
                          </div>
                        </div>
                      </c:if>

                      <div class="flex flex-col sm:flex-row gap-2.5">
                        <input type="text" name="staffReply" maxlength="500"
                               placeholder="Nhập ghi chú xử lý / phản hồi gửi cho khách hàng..."
                               class="flex-1 rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500" />
                        <button type="submit"
                                class="px-4 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-bold shadow-sm transition shrink-0">
                          <i class="fa-solid fa-check mr-1"></i> Đánh dấu đã xử lý
                        </button>
                      </div>
                    </form>
                  </c:otherwise>
                </c:choose>
              </div>
            </c:forEach>
          </div>
          <div id="ticketFilterEmpty" class="hidden text-center py-10 text-slate-400 text-sm font-medium">
            Không có khiếu nại nào khớp với trạng thái đã chọn.
          </div>
        </c:otherwise>
      </c:choose>
    </div>
  </main>

  <script>
    let currentTicketFilter = 'ALL';

    function setTicketStatusFilter(status, btn) {
      currentTicketFilter = status;
      document.querySelectorAll('.tk-filter-btn').forEach(b => {
        b.className = 'tk-filter-btn px-3.5 py-1.5 rounded-xl text-xs font-bold border transition bg-slate-50 text-slate-700 border-slate-200 hover:bg-slate-100';
      });
      if (btn) {
        if (status === 'PENDING') {
          btn.className = 'tk-filter-btn px-3.5 py-1.5 rounded-xl text-xs font-bold border transition bg-rose-600 text-white border-rose-600 shadow-sm';
        } else if (status === 'RESOLVED') {
          btn.className = 'tk-filter-btn px-3.5 py-1.5 rounded-xl text-xs font-bold border transition bg-emerald-600 text-white border-emerald-600 shadow-sm';
        } else {
          btn.className = 'tk-filter-btn px-3.5 py-1.5 rounded-xl text-xs font-bold border transition bg-slate-900 text-white border-slate-900 shadow-sm';
        }
      }
      applyTicketFilterAndSort();
    }

    function applyTicketFilterAndSort() {
      const container = document.getElementById('ticketListContainer');
      if (!container) return;
      const cards = Array.from(container.querySelectorAll('.ticket-card'));
      const sortMode = document.getElementById('ticketSortSelect')?.value || 'PENDING_FIRST';

      cards.sort((a, b) => {
        const stA = a.dataset.ticketStatus === 'RESOLVED' ? 1 : 0;
        const stB = b.dataset.ticketStatus === 'RESOLVED' ? 1 : 0;
        const tA = parseInt(a.dataset.createdMs || '0', 10);
        const tB = parseInt(b.dataset.createdMs || '0', 10);
        if (sortMode === 'PENDING_FIRST') {
          return stA !== stB ? (stA - stB) : (tB - tA);
        }
        if (sortMode === 'RESOLVED_FIRST') {
          return stA !== stB ? (stB - stA) : (tB - tA);
        }
        if (sortMode === 'OLDEST') {
          return tA - tB;
        }
        return tB - tA;
      });

      let visibleCount = 0;
      cards.forEach(card => {
        container.appendChild(card);
        const show = (currentTicketFilter === 'ALL') || (card.dataset.ticketStatus === currentTicketFilter);
        card.style.display = show ? '' : 'none';
        if (show) visibleCount++;
      });

      const emptyEl = document.getElementById('ticketFilterEmpty');
      if (emptyEl) emptyEl.classList.toggle('hidden', visibleCount > 0);
    }

    function togglePenaltyBox(ticketId, show) {
      const box = document.getElementById('penaltyBox-' + ticketId);
      if (box) box.classList.toggle('hidden', !show);
    }
    function toggleSuspendDays(ticketId, actionVal) {
      const wrap = document.getElementById('suspendDaysWrap-' + ticketId);
      if (wrap) wrap.classList.toggle('hidden', actionVal !== 'TEMP_SUSPEND');
    }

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
