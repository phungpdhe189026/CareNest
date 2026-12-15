<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head><%@ include file="/WEB-INF/jspf/head.jspf" %></head>
<body class="min-h-screen flex flex-col ${sessionScope.easyMode ? 'easy-mode' : ''}">
<%@ include file="/WEB-INF/jspf/navbar.jspf" %>
<main class="flex-1 max-w-7xl w-full mx-auto px-4 py-8 space-y-6">
  <div>
    <h1 class="text-2xl font-extrabold text-slate-900">Mua thiết bị chăm sóc</h1>
    <p class="text-sm text-slate-500 mt-1">Mỗi đơn gồm một thiết bị. Nhân viên sẽ xác nhận và chuẩn bị thiết bị cho bạn.</p>
  </div>
  <c:if test="${not empty deviceMessage}"><div data-auto-dismiss="5000" role="status" class="p-4 rounded-2xl bg-emerald-50 text-emerald-800"><c:out value="${deviceMessage}"/></div></c:if>
  <c:if test="${not empty deviceError}"><div data-auto-dismiss="5000" role="alert" class="p-4 rounded-2xl bg-rose-50 text-rose-800"><c:out value="${deviceError}"/></div></c:if>

  <section class="bg-white rounded-3xl border border-slate-200 p-6 shadow-sm">
    <c:choose>
      <c:when test="${empty product}"><p class="text-slate-600">Thiết bị hiện đã hết hàng. Bạn vẫn có thể theo dõi đơn đã đặt bên dưới.</p></c:when>
      <c:otherwise>
        <div class="mb-5"><h2 class="text-lg font-bold"><c:out value="${product.device_name}"/></h2><p class="text-sm text-slate-500">Model: <c:out value="${product.model}"/> · Số lượng: 1</p><div class="text-xl font-extrabold text-brand-600 mt-2"><fmt:formatNumber value="${product.sale_price}" maxFractionDigits="2"/> VNĐ</div></div>
        <form method="post" action="${pageContext.request.contextPath}/customer/devices" class="grid sm:grid-cols-2 gap-4">
          <input type="hidden" name="csrfToken" value="${sessionScope.deviceCsrfToken}"/>
          <input type="hidden" name="action" value="create"/>
          <input type="hidden" name="paymentMethod" value="COD"/>
          <label class="text-sm font-semibold">Tên người nhận
            <input name="receiverName" autocomplete="name" required maxlength="100" value="<c:out value='${not empty param.receiverName ? param.receiverName : sessionScope.currentUser.fullName}'/>" class="mt-1 w-full border border-slate-300 rounded-xl px-3 py-2"/>
          </label>
          <label class="text-sm font-semibold">Số điện thoại
            <input name="receiverPhone" type="tel" autocomplete="tel" required maxlength="20" value="<c:out value='${not empty param.receiverPhone ? param.receiverPhone : sessionScope.currentUser.phone}'/>" class="mt-1 w-full border border-slate-300 rounded-xl px-3 py-2"/>
          </label>
          <label class="text-sm font-semibold sm:col-span-2">Địa chỉ nhận hàng
            <input name="deliveryAddress" autocomplete="street-address" required maxlength="255" value="<c:out value='${param.deliveryAddress}'/>" class="mt-1 w-full border border-slate-300 rounded-xl px-3 py-2"/>
          </label>
          <label class="text-sm font-semibold sm:col-span-2">Ghi chú (không bắt buộc)
            <textarea name="note" maxlength="2000" class="mt-1 w-full border border-slate-300 rounded-xl px-3 py-2"><c:out value="${param.note}"/></textarea>
          </label>
          <div class="sm:col-span-2 flex flex-wrap justify-between items-center gap-4"><p class="text-sm text-slate-600">Thanh toán khi nhận hàng (COD)</p><button class="px-6 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-semibold">Đặt mua thiết bị</button></div>
        </form>
      </c:otherwise>
    </c:choose>
  </section>

  <section class="space-y-4">
    <h2 class="text-lg font-bold">Lịch sử mua thiết bị</h2>
    <c:set var="orderTime" value="${DateTimeFormatter.ofPattern('dd/MM/yyyy HH:mm')}"/>
    <c:if test="${empty orders}"><p class="bg-white border border-slate-200 rounded-3xl p-6 text-slate-500">Chưa có đơn thiết bị.</p></c:if>
    <c:forEach var="o" items="${orders}">
      <%@ include file="/WEB-INF/views/device/device-order-card.jspf" %>
    </c:forEach>
  </section>
</main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
