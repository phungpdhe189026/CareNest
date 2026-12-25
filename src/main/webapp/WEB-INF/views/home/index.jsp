<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
</head>
<body class="min-h-screen flex flex-col ${sessionScope.easyMode ? 'easy-mode' : ''}">

  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main class="flex-1 w-full">
    <!-- Hero -->
    <section class="bg-gradient-to-br from-brand-900 via-brand-800 to-teal-700 text-white py-14 sm:py-20">
      <div class="max-w-7xl mx-auto px-4 grid lg:grid-cols-2 gap-10 items-center">
        <div class="space-y-5">
          <span class="inline-flex items-center gap-2 bg-white/15 px-3.5 py-1.5 rounded-full text-xs font-semibold text-teal-100 border border-white/20">
            <i class="fa-solid fa-shield-heart"></i> Nền tảng chăm sóc sức khỏe người cao tuổi tại nhà an toàn, tận tâm
          </span>
          <h1 class="text-3xl sm:text-5xl font-extrabold leading-tight">
            AnTâmCare — <span class="text-teal-200">Chăm sóc tận tâm, An tâm mỗi ngày</span>
          </h1>
          <p class="text-teal-50/90 text-base sm:text-lg leading-relaxed">
            Thiết kế tối ưu cho người 50–75 tuổi tự chủ và gia đình bận rộn: đặt điều dưỡng tại nhà hoặc đồng hành đi khám, tự động ghép người quen gần nhất, theo dõi sức khỏe &amp; báo khẩn cấp cho người thân 24/7.
          </p>
          <div class="flex flex-wrap gap-3 pt-2">
            <c:if test="${sessionScope.currentUser.role == 'ELDERLY' || sessionScope.currentUser.role == 'FAMILY'}">
              <a href="${pageContext.request.contextPath}/customer/booking"
                 class="px-6 py-3.5 rounded-xl bg-white text-brand-800 font-bold hover:bg-teal-50 shadow-lg transition flex items-center gap-2">
                <i class="fa-solid fa-calendar-plus"></i> Đặt lịch chăm sóc ngay
              </a>
            </c:if>
            <c:if test="${empty sessionScope.currentUser}">
              <a href="${pageContext.request.contextPath}/register"
                 class="px-5 py-3.5 rounded-xl bg-brand-700/80 hover:bg-brand-600 text-white font-semibold border border-teal-400/40 transition">
                Đăng ký tài khoản miễn phí
              </a>
            </c:if>
          </div>
        </div>

        <div class="bg-white/10 rounded-3xl p-6 border border-white/20 shadow-2xl space-y-4">
          <div class="flex items-center justify-between border-b border-white/15 pb-4">
            <div>
              <p class="text-xs text-teal-200 uppercase font-bold">Trung tâm vận hành số</p>
              <p class="text-lg font-bold">Tự động hóa điều phối &amp; an toàn</p>
            </div>
            <span class="px-3 py-1 rounded-full bg-emerald-500/20 text-emerald-200 text-xs font-bold border border-emerald-400/30">
              <i class="fa-solid fa-circle text-[8px] mr-1"></i> Sẵn sàng 24/7
            </span>
          </div>
          <div class="grid grid-cols-3 gap-3 text-center">
            <div class="bg-white/10 rounded-2xl p-3.5">
              <i class="fa-solid fa-wand-magic-sparkles text-teal-200 text-xl mb-1"></i>
              <div class="text-sm font-extrabold">Tự ghép điều dưỡng</div>
              <div class="text-[11px] text-teal-100">Ưu tiên người quen &amp; gần nhà</div>
            </div>
            <div class="bg-white/10 rounded-2xl p-3.5">
              <i class="fa-solid fa-location-dot text-amber-300 text-xl mb-1"></i>
              <div class="text-sm font-extrabold">Xác nhận đến nơi</div>
              <div class="text-[11px] text-teal-100">Vị trí &amp; mã 6 số rõ ràng</div>
            </div>
            <div class="bg-white/10 rounded-2xl p-3.5">
              <i class="fa-solid fa-heart-pulse text-rose-300 text-xl mb-1"></i>
              <div class="text-sm font-extrabold">Báo khẩn 24/7</div>
              <div class="text-[11px] text-teal-100">Hỏi thăm &amp; báo người thân</div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <%-- Nút gọi SOS cố định ở góc dưới bên trái. --%>
    <%@ include file="/WEB-INF/jspf/sos-call-button.jspf" %>

    <!-- 5-Step Smart Process -->
    <section id="process-section" class="max-w-7xl mx-auto px-4 py-14">
      <div class="text-center max-w-2xl mx-auto mb-10">
        <span class="text-xs font-bold uppercase tracking-wider text-brand-600">Quy trình khép kín</span>
        <h2 class="text-2xl sm:text-3xl font-extrabold text-slate-900 mt-1">5 Bước Chăm Sóc Thông Minh Tại AnTâmCare</h2>
      </div>
      <div class="grid sm:grid-cols-2 lg:grid-cols-5 gap-4">
        <div class="bg-white rounded-2xl p-5 border border-slate-200 shadow-xs">
          <div class="flex items-center justify-between mb-3">
            <div class="w-10 h-10 rounded-xl bg-brand-50 text-brand-700 flex items-center justify-center"><i class="fa-solid fa-wand-magic-sparkles"></i></div>
            <span class="text-xs font-bold text-slate-400">01</span>
          </div>
          <h3 class="font-bold text-slate-900 text-sm mb-1">Tự gợi ý &amp; Ghép ca</h3>
          <p class="text-xs text-slate-600">Đọc hồ sơ sức khỏe để gợi ý gói phù hợp và tự động chọn điều dưỡng gần nhất.</p>
        </div>
        <div class="bg-white rounded-2xl p-5 border border-slate-200 shadow-xs">
          <div class="flex items-center justify-between mb-3">
            <div class="w-10 h-10 rounded-xl bg-brand-50 text-brand-700 flex items-center justify-center"><i class="fa-solid fa-credit-card"></i></div>
            <span class="text-xs font-bold text-slate-400">02</span>
          </div>
          <h3 class="font-bold text-slate-900 text-sm mb-1">Thanh toán linh hoạt</h3>
          <p class="text-xs text-slate-600">Hỗ trợ trả ngay, nhờ người thân trả hộ hoặc trả sau khi xong ca đơn lẻ.</p>
        </div>
        <div class="bg-white rounded-2xl p-5 border border-slate-200 shadow-xs">
          <div class="flex items-center justify-between mb-3">
            <div class="w-10 h-10 rounded-xl bg-brand-50 text-brand-700 flex items-center justify-center"><i class="fa-solid fa-list-check"></i></div>
            <span class="text-xs font-bold text-slate-400">03</span>
          </div>
          <h3 class="font-bold text-slate-900 text-sm mb-1">Xác thực rõ ràng</h3>
          <p class="text-xs text-slate-600">Kiểm tra vị trí &amp; mã 6 số khi điều dưỡng đến nơi và làm đủ các bước chăm sóc.</p>
        </div>
        <div class="bg-white rounded-2xl p-5 border border-slate-200 shadow-xs">
          <div class="flex items-center justify-between mb-3">
            <div class="w-10 h-10 rounded-xl bg-brand-50 text-brand-700 flex items-center justify-center"><i class="fa-solid fa-file-medical"></i></div>
            <span class="text-xs font-bold text-slate-400">04</span>
          </div>
          <h3 class="font-bold text-slate-900 text-sm mb-1">Báo cáo đồng bộ</h3>
          <p class="text-xs text-slate-600">Lưu chỉ số sức khỏe (huyết áp, nhịp tim) và đơn thuốc sau ca vào hồ sơ dài hạn.</p>
        </div>
        <div class="bg-white rounded-2xl p-5 border border-slate-200 shadow-xs">
          <div class="flex items-center justify-between mb-3">
            <div class="w-10 h-10 rounded-xl bg-brand-50 text-brand-700 flex items-center justify-center"><i class="fa-solid fa-shield-halved"></i></div>
            <span class="text-xs font-bold text-slate-400">05</span>
          </div>
          <h3 class="font-bold text-slate-900 text-sm mb-1">Hỗ trợ khẩn cấp 24/7</h3>
          <p class="text-xs text-slate-600">Xác nhận "Tôi ổn", tự động báo qua người thân trước khi gọi nhân viên tổng đài.</p>
        </div>
      </div>
    </section>

    <!-- Core Services -->
    <section id="services-section" class="max-w-7xl mx-auto px-4 pb-10">
      <div class="bg-white rounded-3xl border border-slate-200 p-6 sm:p-8 shadow-xs">
        <h2 class="text-xl sm:text-2xl font-extrabold text-slate-900 mb-6">Nhóm dịch vụ trọng tâm</h2>
        <div class="grid sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <div class="p-4 rounded-2xl bg-slate-50 border border-slate-200">
            <i class="fa-solid fa-hospital-user text-brand-600 text-2xl mb-2"></i>
            <h3 class="font-bold text-slate-900 text-sm">Đồng hành đi khám bệnh</h3>
            <p class="text-xs text-slate-600 mt-1">Đón tại nhà, hỗ trợ thủ tục bệnh viện, ghi nhận đơn thuốc và đưa về an toàn.</p>
          </div>
          <div class="p-4 rounded-2xl bg-slate-50 border border-slate-200">
            <i class="fa-solid fa-hand-holding-heart text-brand-600 text-2xl mb-2"></i>
            <h3 class="font-bold text-slate-900 text-sm">Chăm sóc tại nhà</h3>
            <p class="text-xs text-slate-600 mt-1">Đo huyết áp, nhịp tim, nhắc uống thuốc đúng giờ, hỗ trợ sinh hoạt &amp; bầu bạn tinh thần.</p>
          </div>
          <div class="p-4 rounded-2xl bg-slate-50 border border-slate-200">
            <i class="fa-solid fa-person-walking-with-cane text-brand-600 text-2xl mb-2"></i>
            <h3 class="font-bold text-slate-900 text-sm">Phục hồi chức năng</h3>
            <p class="text-xs text-slate-600 mt-1">Tập vận động nhẹ, trị liệu khớp &amp; cơ theo giáo án chuẩn cho người trung niên, cao tuổi.</p>
          </div>
          <div class="p-4 rounded-2xl bg-slate-50 border border-slate-200">
            <i class="fa-solid fa-kit-medical text-brand-600 text-2xl mb-2"></i>
            <h3 class="font-bold text-slate-900 text-sm">Theo dõi bệnh mãn tính</h3>
            <p class="text-xs text-slate-600 mt-1">Kiểm soát huyết áp, tiểu đường, chăm sóc sau tiểu phẫu và phát hiện bất thường.</p>
          </div>
        </div>
      </div>
    </section>
  </main>

  <%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
