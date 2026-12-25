<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 w-full max-w-[1600px] mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
    <!-- Header -->
    <div>
      <h1 class="text-2xl font-extrabold text-slate-900">Quản lý &amp; Xử lý Đánh giá sau ca</h1>
      <p class="text-sm text-slate-500">Theo dõi phản hồi đánh giá của khách hàng và trả lời CSKH sau ca chăm sóc.</p>
    </div>

    <!-- Thông báo -->
    <c:if test="${param.replied == '1'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-medium text-emerald-800 flex items-center gap-2">
        <i class="fa-solid fa-reply"></i>
        <span>Đã đăng phản hồi của nhân viên CSKH và gửi thông báo tới khách hàng.</span>
      </div>
    </c:if>

    <!-- 3 KPI Cards -->
    <div class="grid sm:grid-cols-3 gap-4">
      <div class="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
        <div class="flex items-center justify-between">
          <div class="text-xs font-semibold text-slate-500">Tổng số đánh giá</div>
          <span class="w-8 h-8 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center text-sm">
            <i class="fa-solid fa-star"></i>
          </span>
        </div>
        <div class="text-2xl font-extrabold text-slate-900 mt-2">${kpis.totalReviews}</div>
      </div>

      <div class="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
        <div class="flex items-center justify-between">
          <div class="text-xs font-semibold text-slate-500">Đánh giá thấp (&le; 3 sao)</div>
          <span class="w-8 h-8 rounded-xl bg-rose-50 text-rose-600 flex items-center justify-center text-sm">
            <i class="fa-solid fa-star-half-stroke"></i>
          </span>
        </div>
        <div class="text-2xl font-extrabold text-rose-600 mt-2">${kpis.lowRatingReviews}</div>
      </div>

      <div class="bg-white rounded-2xl border border-slate-200 p-5 shadow-sm">
        <div class="flex items-center justify-between">
          <div class="text-xs font-semibold text-slate-500">Chưa phản hồi</div>
          <span class="w-8 h-8 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center text-sm">
            <i class="fa-regular fa-comment-dots"></i>
          </span>
        </div>
        <div class="text-2xl font-extrabold text-amber-600 mt-2">${kpis.unrepliedReviews}</div>
      </div>
    </div>

    <!-- Thanh tìm kiếm & lọc -->
    <form id="reviewFilterForm" action="${pageContext.request.contextPath}/staff/reviews" method="GET"
          class="bg-white rounded-3xl border border-slate-200 p-5 shadow-sm grid sm:grid-cols-2 lg:grid-cols-5 gap-3 items-end">
      <input type="hidden" name="page" id="pageInput" value="1" />
      <div class="lg:col-span-2">
        <label class="block text-xs font-semibold text-slate-600 mb-1">Tìm kiếm Đánh giá</label>
        <input type="text" name="rq" value="${rq}" placeholder="Tên khách hàng, điều dưỡng, mã đơn, nhận xét..."
               class="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm" />
      </div>

      <div>
        <label class="block text-xs font-semibold text-slate-600 mb-1">Mức đánh giá</label>
        <select name="ratingFilter" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm">
          <option value="ALL" ${ratingFilter == 'ALL' ? 'selected' : ''}>Tất cả</option>
          <option value="LOW" ${ratingFilter == 'LOW' ? 'selected' : ''}>Đánh giá thấp (&le; 3 sao)</option>
          <option value="HIGH" ${ratingFilter == 'HIGH' ? 'selected' : ''}>Đánh giá tốt (&ge; 4 sao)</option>
        </select>
      </div>

      <div>
        <label class="block text-xs font-semibold text-slate-600 mb-1">Trạng thái phản hồi</label>
        <select name="replyFilter" class="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm">
          <option value="ALL" ${replyFilter == 'ALL' ? 'selected' : ''}>Tất cả</option>
          <option value="UNREPLIED" ${replyFilter == 'UNREPLIED' ? 'selected' : ''}>Chưa phản hồi</option>
          <option value="REPLIED" ${replyFilter == 'REPLIED' ? 'selected' : ''}>Đã phản hồi</option>
        </select>
      </div>

      <div class="flex gap-2">
        <a href="${pageContext.request.contextPath}/staff/reviews"
           class="px-3.5 py-2 rounded-xl border border-slate-300 text-xs font-semibold text-slate-700 hover:bg-slate-100">
          Đặt lại
        </a>
        <button type="submit"
                class="flex-1 px-4 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-xs font-bold shadow-sm">
          <i class="fa-solid fa-filter mr-1"></i> Lọc
        </button>
      </div>
    </form>

    <!-- Danh sách đánh giá -->
    <div class="space-y-4">
      <div class="flex items-center justify-between text-xs text-slate-500 px-1">
        <span>Hiển thị <strong class="text-slate-800">${startItem}&ndash;${endItem}</strong> / <strong class="text-slate-800">${totalRows}</strong> đánh giá (20 đánh giá/trang)</span>
        <c:if test="${totalPages > 1}">
          <span>Trang <strong class="text-slate-800">${page}</strong>/${totalPages}</span>
        </c:if>
      </div>
      <c:choose>
        <c:when test="${empty reviews}">
          <div class="bg-white rounded-3xl border border-slate-200 p-12 text-center shadow-sm text-slate-500">
            <i class="fa-solid fa-star-half-stroke text-4xl text-slate-300 mb-3"></i>
            <p class="font-bold text-slate-700">Chưa có đánh giá nào phù hợp bộ lọc</p>
          </div>
        </c:when>
        <c:otherwise>
          <c:forEach var="r" items="${reviews}">
            <div class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm flex flex-col lg:flex-row lg:items-center justify-between gap-6">
              <div class="space-y-2.5 flex-1">
                <div class="flex flex-wrap items-center gap-2">
                  <span class="px-3 py-1 rounded-full text-xs font-extrabold ${r.rating <= 3 ? 'bg-rose-100 text-rose-800' : 'bg-amber-100 text-amber-800'}">
                    ${r.rating} <i class="fa-solid fa-star"></i>
                  </span>
                  <span class="px-2.5 py-0.5 rounded-lg bg-slate-100 text-slate-800 text-xs font-bold">#${r.bookingCode}</span>
                  <span class="text-xs font-semibold text-brand-700"><c:out value="${r.serviceName}" /></span>
                </div>

                <div class="text-sm font-bold text-slate-900">
                  Khách hàng: <c:out value="${r.customerName}" /> &rarr; Điều dưỡng: <c:out value="${r.caregiverName}" />
                  <span class="text-xs font-normal text-slate-400 ml-2">
                    &bull; <fmt:formatDate value="${r.createdAt}" pattern="HH:mm dd/MM/yyyy" />
                  </span>
                </div>

                <div class="rounded-2xl bg-slate-50 border border-slate-200/80 px-4 py-3 text-sm text-slate-800">
                  <c:out value="${not empty r.comment ? r.comment : '(Khách hàng không để lại nhận xét văn bản)'}" />
                </div>

                <c:if test="${not empty r.staffReply}">
                  <div class="rounded-2xl bg-brand-50/70 border border-brand-200 px-4 py-3 text-sm text-brand-900">
                    <div class="text-xs font-bold text-brand-700 mb-0.5">
                      <i class="fa-solid fa-reply mr-1"></i>Phản hồi CSKH
                      <c:if test="${not empty r.staffName}">(<c:out value="${r.staffName}" />)</c:if>:
                    </div>
                    <c:out value="${r.staffReply}" />
                  </div>
                </c:if>
              </div>

              <div class="flex flex-col gap-2 lg:w-56 shrink-0">
                <button type="button"
                        onclick="openReplyReviewModal('${r.reviewId}', '${r.bookingCode}')"
                        class="w-full px-4 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-xs font-bold shadow-sm transition">
                  <i class="fa-solid fa-reply mr-1"></i> ${empty r.staffReply ? 'Phản hồi khách hàng' : 'Sửa phản hồi'}
                </button>
              </div>
            </div>
          </c:forEach>
        </c:otherwise>
      </c:choose>

      <c:if test="${totalPages > 1}">
        <div class="bg-white rounded-2xl border border-slate-200 px-5 py-3.5 shadow-sm flex flex-wrap items-center justify-between gap-3">
          <div class="text-xs text-slate-500">
            Hiển thị <strong>${startItem}&ndash;${endItem}</strong> / <strong>${totalRows}</strong> đánh giá &bull; Trang <strong>${page}</strong>/${totalPages}
          </div>
          <div class="flex flex-wrap items-center gap-1.5">
            <c:if test="${page > 1}">
              <button type="button" onclick="goToPage(${page - 1})"
                      class="px-3 py-1.5 rounded-xl border border-slate-300 hover:bg-slate-100 text-xs font-bold text-slate-700">&laquo; Trước</button>
            </c:if>
            <c:forEach var="p" begin="1" end="${totalPages}">
              <c:if test="${p == 1 || p == totalPages || (p >= page - 2 && p <= page + 2)}">
                <button type="button" onclick="goToPage(${p})"
                        class="px-3 py-1.5 rounded-xl border text-xs font-bold transition ${p == page ? 'bg-brand-600 text-white border-brand-600' : 'border-slate-200 text-slate-700 hover:bg-slate-100'}">${p}</button>
              </c:if>
            </c:forEach>
            <c:if test="${page < totalPages}">
              <button type="button" onclick="goToPage(${page + 1})"
                      class="px-3 py-1.5 rounded-xl border border-slate-300 hover:bg-slate-100 text-xs font-bold text-slate-700">Sau &raquo;</button>
            </c:if>
          </div>
        </div>
      </c:if>
    </div>
  </main>

  <!-- Modal Phản hồi Review -->
  <div id="replyReviewModal" class="fixed inset-0 z-50 hidden items-center justify-center bg-slate-900/50 p-4">
    <div class="bg-white rounded-3xl max-w-lg w-full p-6 shadow-2xl space-y-4">
      <div class="flex items-center justify-between border-b border-slate-100 pb-3">
        <h2 class="text-lg font-extrabold text-slate-900">Phản hồi Đánh giá đơn <span id="replyBookingLabel" class="text-brand-600"></span></h2>
        <button type="button" onclick="closeModal('replyReviewModal')" class="text-slate-400 hover:text-slate-600 text-xl">&times;</button>
      </div>
      <form action="${pageContext.request.contextPath}/staff/reviews" method="POST" class="space-y-4">
        <input type="hidden" name="action" value="reply_review" />
        <input type="hidden" name="reviewId" id="replyReviewId" />
        <div>
          <label class="block text-xs font-semibold text-slate-600 mb-1">Nội dung phản hồi CSKH <span class="text-rose-500">*</span></label>
          <textarea name="staffReply" rows="4" required placeholder="Cảm ơn phản hồi của quý khách..."
                    class="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"></textarea>
        </div>
        <div class="flex justify-end gap-2">
          <button type="button" onclick="closeModal('replyReviewModal')" class="px-4 py-2 rounded-xl border border-slate-300 text-xs font-semibold text-slate-700">Đóng</button>
          <button type="submit" class="px-5 py-2 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-xs font-bold shadow-sm">Gửi phản hồi</button>
        </div>
      </form>
    </div>
  </div>

  <script>
    function goToPage(p) {
      document.getElementById('pageInput').value = p;
      document.getElementById('reviewFilterForm').submit();
    }
    function openReplyReviewModal(reviewId, bookingCode) {
      document.getElementById('replyReviewId').value = reviewId;
      document.getElementById('replyBookingLabel').textContent = '#' + bookingCode;
      const m = document.getElementById('replyReviewModal');
      m.classList.remove('hidden');
      m.classList.add('flex');
    }
    function closeModal(id) {
      const m = document.getElementById(id);
      m.classList.add('hidden');
      m.classList.remove('flex');
    }
  </script>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
