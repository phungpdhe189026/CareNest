<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
  <%@ include file="/WEB-INF/jspf/head.jspf" %>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/device-orders.css?v=20261216-2">
  <script defer charset="UTF-8" src="${pageContext.request.contextPath}/assets/js/device-orders.js?v=20261216-3"></script>
</head>
<body class="device-page ${sessionScope.easyMode ? 'easy-mode' : ''}">
<%@ include file="/WEB-INF/jspf/navbar.jspf" %>
<fmt:setLocale value="vi_VN"/>
<c:set var="base" value="${pageContext.request.contextPath}${staffView ? '/staff/devices' : '/customer/devices'}"/>
<main class="device-main shop">
  <div class="device-heading">
    <div>
      <h1>${staffView ? 'Quản lý đơn thiết bị' : 'Mua thiết bị chăm sóc'}</h1>
      <c:if test="${staffView}"><p>Tiếp nhận đơn hàng, xác nhận thanh toán và theo dõi quá trình giao thiết bị.</p></c:if>
    </div>
    <c:if test="${staffView}">
      <div class="available-stock" role="status">
        <i class="fa-solid fa-boxes-stacked" aria-hidden="true"></i>
        <div>Thiết bị khả dụng<strong><fmt:formatNumber value="${availableDeviceCount}"/> thiết bị</strong></div>
      </div>
    </c:if>
    <c:if test="${not staffView}">
      <button type="button" class="link" id="guide-open"><i class="fa-regular fa-circle-question"></i> Hướng dẫn mua hàng</button>
      <dialog id="guide" aria-labelledby="guide-title">
        <h2 id="guide-title">Hướng dẫn mua hàng</h2>
        <ol>
          <li>Chọn số lượng đồng hồ và điền thông tin người nhận.</li>
          <li>Chọn cách thanh toán, kiểm tra tổng tiền rồi đặt hàng.</li>
          <li>Nếu chọn online, hoàn tất thanh toán trên VNPAY rồi quay về xem kết quả đơn hàng.</li>
          <li>Vào “Đơn của tôi” để xem tiến độ hoặc tiếp tục thanh toán.</li>
        </ol>
        <form method="dialog"><button class="primary">Đã hiểu</button></form>
      </dialog>
    </c:if>
  </div>
  <c:if test="${not staffView}">
    <nav class="device-tabs" aria-label="Thiết bị">
      <a href="${base}" ${not ordersTab and empty transfer ? 'aria-current="page"' : ''}>Mua thiết bị</a>
      <a href="${base}?tab=orders" ${ordersTab or not empty transfer ? 'aria-current="page"' : ''}>Đơn của tôi</a>
    </nav>
  </c:if>
  <c:if test="${not empty deviceMessage}"><p class="notice" role="status" data-auto-dismiss="5000"><c:out value="${deviceMessage}"/></p></c:if>
  <c:if test="${not empty deviceError}"><p class="notice error" role="alert" data-auto-dismiss="5000"><c:out value="${deviceError}"/></p></c:if>
  <c:if test="${not staffView and param.payment == 'success'}"><p class="notice" role="status">Đã ghi nhận kết quả thanh toán VNPAY. Vui lòng kiểm tra trạng thái đơn bên dưới.</p></c:if>
  <c:if test="${not staffView and param.payment == 'failed'}"><p class="notice error" role="alert">Thanh toán VNPAY chưa thành công hoặc kết quả không hợp lệ. Nếu tài khoản đã bị trừ tiền, vui lòng liên hệ nhân viên trước khi thanh toán lại.</p></c:if>
  <c:if test="${not checkoutReady}"><p class="notice error" role="alert">Đặt hàng đang tạm ngưng để cập nhật cơ sở dữ liệu. Vui lòng liên hệ quản trị viên.</p></c:if>
  <c:choose>
    <c:when test="${ordersTab}">
      <c:set var="orderTime" value="${DateTimeFormatter.ofPattern('dd/MM/yyyy HH:mm')}"/>
      <c:if test="${empty orders}">
        <section class="panel empty-orders">
          <i class="fa-solid fa-box-open"></i>
          <h2>${staffView ? 'Chưa có đơn hàng' : 'Bạn chưa có đơn hàng'}</h2>
          <c:if test="${not staffView}"><a class="primary" href="${base}">Mua thiết bị</a></c:if>
        </section>
      </c:if>
      <c:forEach var="o" items="${orders}">
        <%@ include file="device-order-card.jspf" %>
      </c:forEach>
    </c:when>
    <c:when test="${not empty transfer}">
      <%@ include file="device-transfer.jspf" %>
    </c:when>
    <c:otherwise>
      <%@ include file="device-checkout.jspf" %>
    </c:otherwise>
  </c:choose>
</main>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
