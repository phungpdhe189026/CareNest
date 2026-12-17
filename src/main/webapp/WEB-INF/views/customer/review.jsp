<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col bg-slate-50 ${sessionScope.easyMode ? 'easy-mode' : ''}">
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 max-w-3xl w-full mx-auto px-4 py-8 space-y-6">
    <!-- Header -->
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 class="text-2xl font-extrabold text-slate-900">Báo cáo sau ca &amp; Đánh giá dịch vụ</h1>
        <p class="text-sm text-slate-500">Mã đặt lịch: <strong class="text-slate-800">#<c:out value="${booking.bookingCode}" /></strong></p>
      </div>
      <a href="${pageContext.request.contextPath}/customer/appointments"
         class="px-4 py-2 rounded-xl bg-white hover:bg-slate-100 border border-slate-200 text-xs font-bold text-slate-700 shadow-sm transition inline-flex items-center gap-1.5">
        <i class="fa-solid fa-arrow-left"></i>
        <span>Quay lại lịch hẹn</span>
      </a>
    </div>

    <!-- Thông báo kết quả -->
    <c:if test="${param.saved == 'created'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-emerald-50 border border-emerald-200 px-4 py-3 text-sm font-medium text-emerald-800 flex items-center gap-2">
        <i class="fa-solid fa-circle-check"></i>
        <span>Cảm ơn bạn đã gửi đánh giá! Bạn có thể chỉnh sửa tiêu chí hoặc nhận xét bất kỳ lúc nào bên dưới.</span>
      </div>
    </c:if>
    <c:if test="${param.saved == 'updated'}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-brand-50 border border-brand-200 px-4 py-3 text-sm font-medium text-brand-800 flex items-center gap-2">
        <i class="fa-solid fa-pen-to-square"></i>
        <span>Đã cập nhật đánh giá và nhận xét của bạn thành công!</span>
      </div>
    </c:if>
    <c:if test="${not empty param.error}">
      <div data-auto-dismiss="5000" class="rounded-2xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-800 flex items-center gap-2">
        <i class="fa-solid fa-triangle-exclamation"></i>
        <span>Không thể lưu đánh giá (đơn chưa hoàn thành hoặc dữ liệu không hợp lệ).</span>
      </div>
    </c:if>

    <!-- Báo cáo sau ca -->
    <c:choose>
      <c:when test="${not empty report}">
        <div class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-4">
          <div class="flex items-center justify-between border-b border-slate-100 pb-3">
            <h2 class="text-lg font-bold text-slate-900">
              <i class="fa-solid fa-file-medical text-brand-600 mr-1.5"></i>
              Báo cáo tình trạng sau ca (Post-Shift Status Report)
            </h2>
            <span class="px-2.5 py-1 rounded-full text-xs font-bold ${report.abnormalTrend ? 'bg-rose-100 text-rose-800' : 'bg-emerald-100 text-emerald-800'}">
              ${report.abnormalTrend ? 'Có dấu hiệu bất thường' : 'Chỉ số ổn định'}
            </span>
          </div>

          <div class="grid sm:grid-cols-3 gap-3 text-sm bg-slate-50 p-4 rounded-2xl border border-slate-200/70">
            <div>
              <span class="text-xs text-slate-500 block">Huyết áp</span>
              <strong class="text-slate-900">
                <c:out value="${not empty report.systolicBp ? report.systolicBp : '--'}" />/<c:out value="${not empty report.diastolicBp ? report.diastolicBp : '--'}" /> mmHg
              </strong>
            </div>
            <div>
              <span class="text-xs text-slate-500 block">Nhịp tim</span>
              <strong class="text-slate-900">
                <c:out value="${not empty report.heartRate ? report.heartRate : '--'}" /> bpm
              </strong>
            </div>
            <div>
              <span class="text-xs text-slate-500 block">Nhiệt độ</span>
              <strong class="text-slate-900">
                <c:out value="${not empty report.temperature ? report.temperature : '--'}" /> °C
              </strong>
            </div>
          </div>

          <div class="space-y-2 text-sm text-slate-700 whitespace-pre-line">
            <p>
              <strong>Sự cố nhỏ:</strong>
              <c:out value="${not empty report.minorIncidents ? report.minorIncidents : 'Không ghi nhận sự cố'}" />
            </p>
            <p>
              <strong>Tóm tắt sức khỏe:</strong>
              <c:out value="${not empty report.healthSummary ? report.healthSummary : 'Không có ghi chú thêm'}" />
            </p>
          </div>
        </div>
      </c:when>
      <c:otherwise>
        <div class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm text-sm text-slate-500">
          <i class="fa-regular fa-file-lines mr-1.5"></i> Chưa có báo cáo sau ca cho đơn đặt lịch này.
        </div>
      </c:otherwise>
    </c:choose>

    <!-- Phản hồi từ CSKH nếu đã có -->
    <c:if test="${not empty existingReview && not empty existingReview.staffReply}">
      <div class="rounded-3xl bg-brand-50/80 border border-brand-200 p-5 shadow-sm space-y-1">
        <div class="text-xs font-bold text-brand-700 uppercase tracking-wider">
          <i class="fa-solid fa-reply mr-1"></i> Phản hồi từ AnTâmCare
        </div>
        <p class="text-sm text-brand-950"><c:out value="${existingReview.staffReply}" /></p>
      </div>
    </c:if>

    <!-- Form Đánh giá theo phong cách ShopeeFood (chỉ mở sau khi ca đã Check-out COMPLETED) -->
    <c:choose>
      <c:when test="${booking.bookingStatus == 'COMPLETED'}">
        <c:set var="curRating" value="${not empty existingReview ? existingReview.rating : 5}" />
        <form action="${pageContext.request.contextPath}/customer/review" method="POST"
              class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm space-y-6">
      <input type="hidden" name="bookingId" value="${booking.bookingId}" />
      <input type="hidden" name="rating" id="ratingInput" value="${curRating}" />

      <div class="flex items-center justify-between border-b border-slate-100 pb-3">
        <div>
          <h2 class="text-lg font-extrabold text-slate-900">
            ${not empty existingReview ? 'Chỉnh sửa Đánh giá Caregiver' : 'Bạn thấy ca chăm sóc thế nào?'}
          </h2>
          <p class="text-xs text-slate-500 mt-0.5">Chọn số sao và các tiêu chí nổi bật bên dưới để đánh giá điều dưỡng.</p>
        </div>
        <c:if test="${not empty existingReview}">
          <span class="px-3 py-1 rounded-full bg-amber-50 text-amber-800 border border-amber-200 text-xs font-bold">
            Đã đánh giá ${existingReview.rating} <i class="fa-solid fa-star text-amber-500"></i>
          </span>
        </c:if>
      </div>

      <!-- 1. Chọn sao trực quan -->
      <div class="flex flex-col items-center justify-center py-3 bg-amber-50/50 rounded-2xl border border-amber-100 space-y-2">
        <div class="flex items-center gap-2.5" id="starContainer">
          <c:forEach var="star" begin="1" end="5">
            <button type="button" onclick="setRating(${star})"
                    data-star="${star}"
                    class="star-btn text-3xl transition-transform hover:scale-110 focus:outline-none">
              <i class="fa-solid fa-star"></i>
            </button>
          </c:forEach>
        </div>
        <div id="ratingLabel" class="text-sm font-extrabold text-amber-600">Tuyệt vời</div>
      </div>

      <!-- 2. Tiêu chí đánh giá nhanh (ShopeeFood-style Chips) -->
      <div class="space-y-4">
        <div>
          <div class="text-xs font-bold uppercase tracking-wider text-slate-500 mb-2">
            <i class="fa-solid fa-heart text-rose-500 mr-1"></i> Thái độ &amp; Giao tiếp
          </div>
          <div class="flex flex-wrap gap-2">
            <c:set var="attitudeTags" value="Thái độ tận tâm, nhẹ nhàng|Kiên nhẫn với người cao tuổi|Giao tiếp lịch sự, thân thiện" />
            <c:forTokens var="tag" items="${attitudeTags}" delims="|">
              <label class="cursor-pointer">
                <input type="checkbox" name="criteriaTags" value="${tag}" class="peer sr-only"
                       ${selectedTags.contains(tag) ? 'checked' : ''} />
                <span class="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-full text-xs font-semibold border border-slate-200 bg-slate-50 text-slate-700 peer-checked:bg-amber-500 peer-checked:text-white peer-checked:border-amber-500 hover:border-amber-400 transition">
                  <i class="fa-solid fa-check text-[10px]"></i> ${tag}
                </span>
              </label>
            </c:forTokens>
          </div>
        </div>

        <div>
          <div class="text-xs font-bold uppercase tracking-wider text-slate-500 mb-2">
            <i class="fa-solid fa-clipboard-check text-emerald-600 mr-1"></i> Chất lượng hoàn thành ca
          </div>
          <div class="flex flex-wrap gap-2">
            <c:set var="qualityTags" value="Hoàn thành tốt công việc|Đúng giờ, tác phong chuyên nghiệp|Chăm sóc kỹ lưỡng, sạch sẽ|Theo dõi sức khỏe cẩn thận" />
            <c:forTokens var="tag" items="${qualityTags}" delims="|">
              <label class="cursor-pointer">
                <input type="checkbox" name="criteriaTags" value="${tag}" class="peer sr-only"
                       ${selectedTags.contains(tag) ? 'checked' : ''} />
                <span class="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-full text-xs font-semibold border border-slate-200 bg-slate-50 text-slate-700 peer-checked:bg-brand-600 peer-checked:text-white peer-checked:border-brand-600 hover:border-brand-400 transition">
                  <i class="fa-solid fa-check text-[10px]"></i> ${tag}
                </span>
              </label>
            </c:forTokens>
          </div>
        </div>

        <div id="improveSection" class="hidden">
          <div class="text-xs font-bold uppercase tracking-wider text-rose-500 mb-2">
            <i class="fa-solid fa-circle-exclamation mr-1"></i> Điểm cần cải thiện
          </div>
          <div class="flex flex-wrap gap-2">
            <c:set var="improveTags" value="Đến trễ giờ hẹn|Thao tác còn vội|Chưa hoàn thành đủ quy trình|Cần giao tiếp nhẹ nhàng hơn" />
            <c:forTokens var="tag" items="${improveTags}" delims="|">
              <label class="cursor-pointer">
                <input type="checkbox" name="criteriaTags" value="${tag}" class="peer sr-only"
                       ${selectedTags.contains(tag) ? 'checked' : ''} />
                <span class="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-full text-xs font-semibold border border-rose-200 bg-rose-50/60 text-rose-700 peer-checked:bg-rose-600 peer-checked:text-white peer-checked:border-rose-600 hover:border-rose-400 transition">
                  <i class="fa-solid fa-xmark text-[10px]"></i> ${tag}
                </span>
              </label>
            </c:forTokens>
          </div>
        </div>
      </div>

      <!-- 3. Nhận xét chi tiết -->
      <div>
        <label class="block text-sm font-semibold text-slate-700 mb-1.5">Chia sẻ thêm nhận xét (tùy chọn)</label>
        <textarea name="comment" rows="3" maxlength="400"
                  class="w-full rounded-2xl border border-slate-300 px-4 py-3 text-sm focus:ring-2 focus:ring-brand-500 focus:border-brand-500"
                  placeholder="Hãy chia sẻ thêm trải nghiệm của bạn để điều dưỡng và AnTâmCare phục vụ tốt hơn..."><c:out value="${freeComment}" /></textarea>
      </div>

      <div class="flex justify-end">
        <button type="submit"
                class="px-7 py-3 rounded-2xl bg-brand-600 hover:bg-brand-700 text-white text-sm font-bold shadow-sm transition inline-flex items-center gap-2">
          <i class="fa-solid ${not empty existingReview ? 'fa-pen-to-square' : 'fa-paper-plane'}"></i>
          <span>${not empty existingReview ? 'Cập nhật đánh giá' : 'Gửi đánh giá'}</span>
        </button>
      </div>
    </form>
      </c:when>
      <c:otherwise>
        <div class="rounded-3xl bg-amber-50/80 border border-amber-200 p-5 shadow-sm text-sm text-amber-900 flex items-start gap-3">
          <i class="fa-solid fa-circle-info text-amber-600 mt-0.5"></i>
          <div>
            <div class="font-bold">Đánh giá dịch vụ sẽ mở sau khi điều dưỡng hoàn tất Check-out</div>
            <p class="text-xs text-amber-800 mt-1">
              Bạn đã có thể xem đầy đủ Báo cáo tình trạng sau ca ở phía trên ngay bây giờ (không cần chờ thanh toán). Sau khi hoàn tất thanh toán và điều dưỡng Check-out ca, bạn có thể quay lại trang này để gửi đánh giá.
            </p>
          </div>
        </div>
      </c:otherwise>
    </c:choose>
  </main>

  <script>
    const ratingTexts = {
      1: 'Rất không hài lòng',
      2: 'Chưa hài lòng',
      3: 'Bình thường',
      4: 'Hài lòng',
      5: 'Tuyệt vời!'
    };

    function setRating(val) {
      document.getElementById('ratingInput').value = val;
      document.getElementById('ratingLabel').textContent = ratingTexts[val] || '';
      document.querySelectorAll('.star-btn').forEach(btn => {
        const s = parseInt(btn.dataset.star, 10);
        if (s <= val) {
          btn.classList.add('text-amber-400');
          btn.classList.remove('text-slate-300');
        } else {
          btn.classList.remove('text-amber-400');
          btn.classList.add('text-slate-300');
        }
      });
      const improve = document.getElementById('improveSection');
      if (val <= 3) {
        improve.classList.remove('hidden');
      } else {
        improve.classList.add('hidden');
      }
    }

    if (document.getElementById('ratingInput')) {
      setRating(${not empty existingReview ? existingReview.rating : 5});
    }
  </script>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
