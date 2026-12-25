<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="manager" tagdir="/WEB-INF/tags/manager" %>
<!DOCTYPE html>
<html lang="vi">
    <head>
        <%@ include file="/WEB-INF/jspf/head.jspf" %>
        <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/staff-management.css" />
    </head>
    <body class="min-h-screen flex flex-col bg-slate-50 staff-management">
        <%@ include file="/WEB-INF/jspf/navbar.jspf" %>
        <fmt:setLocale value="vi_VN" />
        <c:url var="home" value="/admin/loyalty"/>
        <c:set var="history" value="${tab == 'history'}"/>
        <c:set var="kinds" value="${{'EARN':'Tích điểm','REDEEM':'Đổi điểm','REFUND':'Hoàn điểm'}}"/>
        <main class="flex-1 w-full max-w-[1600px] mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
            <header class="flex flex-wrap justify-between items-center gap-3">
                <h1 class="text-2xl font-extrabold text-slate-900">Quản lý tích điểm</h1>
                <span class="staff-badge ${rules.enabled ? 'staff-badge-active' : 'staff-badge-inactive'}">
                    ${rules.enabled ? 'Đang hoạt động' : 'Tạm dừng'}
                </span>
            </header>
            <section class="staff-panel staff-overview" aria-label="Tổng quan toàn hệ thống">
                <dl class="staff-stats">
                    <div class="staff-stat"><dt>Khách có điểm</dt><dd><fmt:formatNumber value="${stats.customers}"/></dd></div>
                    <div class="staff-stat"><dt>Tổng điểm đã tích</dt><dd><fmt:formatNumber value="${stats.earned}"/></dd></div>
                    <div class="staff-stat"><dt>Đã đổi trước hoàn điểm</dt><dd><fmt:formatNumber value="${stats.redeemed}"/></dd></div>
                    <div class="staff-stat staff-stat-active"><dt>Điểm đang lưu hành</dt><dd><fmt:formatNumber value="${stats.circulating}"/></dd></div>
                </dl>
            </section>
            <nav aria-label="Quản lý điểm" class="flex flex-wrap gap-2">
                <c:forEach var="key" items="${['','history','settings']}">
                    <a href="${home}?tab=${key}" aria-current="${tab == key ? 'page' : 'false'}"
                       class="px-4 py-2 rounded-xl border text-sm font-semibold ${tab == key ? 'bg-brand-600 border-brand-600 text-white' : 'bg-white text-slate-600 hover:bg-slate-100'}">
                        ${empty key ? 'Điểm khách hàng' : (key == 'history' ? 'Lịch sử giao dịch' : 'Cấu hình')}
                    </a>
                </c:forEach>
            </nav>
            <c:if test="${not empty notice}"><p class="staff-notice staff-notice-success" role="status"><c:out value="${notice}"/></p></c:if>
            <c:choose>
                <c:when test="${tab == 'settings'}">
                    <form method="post" action="${home}?tab=settings" class="staff-panel p-6 space-y-5 max-w-3xl">
                        <input type="hidden" name="csrfToken" value="${sessionScope.rulesToken}" />
                        <c:if test="${not empty rulesError}"><p role="alert" class="text-red-700"><c:out value="${rulesError}"/></p></c:if>
                            <label class="flex gap-3 items-center font-bold">
                                <input type="checkbox" name="enabled" value="1" ${rules.enabled ? 'checked' : ''}/> Bật chương trình tích điểm
                        </label>
                        <div class="grid sm:grid-cols-2 gap-4">
                            <c:set var="labels" value="${{'unit':'Chi tiêu để tích 1 điểm (đ)','step':'Số điểm mỗi mốc đổi','value':'Mức giảm mỗi mốc (đ)','cap':'Giảm tối đa mỗi đơn (%)'}}"/>
                            <c:forEach var="field" items="${['unit','step','value','cap']}">
                                <label class="text-sm font-semibold text-slate-700">${labels[field]}
                                    <input class="mt-2 block w-full border rounded-xl p-3" type="number" name="${field}" min="1"
                                           step="1" max="${field == 'cap' ? 100 : 2147483647}" required value="${rules[field]}"/>
                                </label>
                            </c:forEach>
                        </div>
                        <p class="p-4 bg-brand-50 rounded-xl text-brand-800">Hiện tại, chi tiêu <fmt:formatNumber value="${rules.unit}"/>đ được 1 điểm.
                            Đổi ${rules.step} điểm giảm <fmt:formatNumber value="${rules.value}"/>đ, tối đa ${rules.cap}% mỗi đơn.</p>
                        <p class="text-sm text-slate-500">Thay đổi áp dụng cho giao dịch xác nhận sau khi lưu. Đơn đã chốt vẫn được tích và hoàn điểm theo chính sách cũ.</p>
                        <button class="px-5 py-2.5 rounded-xl bg-brand-600 text-white font-semibold">Lưu cấu hình</button>
                    </form>
                    <script>
                        const configForm = document.querySelector('form[action*="loyalty?tab=settings"]');
                        const inputs = configForm.elements;
                        configForm.addEventListener('input', () => {
                            inputs.value.setCustomValidity(Number(inputs.value.value) > Number(inputs.unit.value) * Number(inputs.step.value)
                                    ? 'Mức giảm vượt số tiền cần chi tiêu để tích đủ điểm.' : '');
                        });
                    </script>
                </c:when>
                <c:otherwise>
                    <c:url var="filterUrl" value="/admin/loyalty">
                        <c:param name="tab" value="${tab}"/><c:param name="q" value="${q}"/><c:param name="role" value="${role}"/>
                        <c:param name="customer" value="${customer}"/><c:param name="kind" value="${kind}"/><c:param name="source" value="${source}"/>
                    </c:url>
                    <section class="staff-panel staff-toolbar">
                        <form class="staff-filter-form" action="${home}" method="get">
                            <input type="hidden" name="tab" value="${tab}" />
                            <c:if test="${history and customer gt 0}">
                                <input type="hidden" name="customer" value="${customer}" /><strong>Khách #${customer}</strong>
                            </c:if>
                            <div class="staff-search">
                                <i class="fa-solid fa-magnifying-glass" aria-hidden="true"></i>
                                <input type="search" aria-label="Tìm kiếm" name="q" value="<c:out value='${q}'/>"
                                       placeholder="Họ tên, số điện thoại${history ? ', mã đơn' : ''}" />
                            </div>
                            <select class="staff-select" name="role" aria-label="Vai trò">
                                <option value="">Tất cả vai trò</option>
                                <option value="ELDERLY" ${role == 'ELDERLY' ? 'selected' : ''}>Elderly</option>
                                <option value="FAMILY" ${role == 'FAMILY' ? 'selected' : ''}>Family</option>
                            </select>
                            <c:if test="${history}">
                                <select class="staff-select" name="kind" aria-label="Loại giao dịch">
                                    <option value="">Tất cả giao dịch</option>
                                    <c:forEach var="k" items="${['EARN','REDEEM','REFUND']}"><option value="${k}" ${k == kind ? 'selected' : ''}>${kinds[k]}</option></c:forEach>
                                    </select>
                                    <select class="staff-select" name="source" aria-label="Nguồn">
                                        <option value="">Tất cả nguồn</option>
                                        <option value="BOOKING" ${source == 'BOOKING' ? 'selected' : ''}>Dịch vụ</option>
                                    <option value="DEVICE_ORDER" ${source == 'DEVICE_ORDER' ? 'selected' : ''}>Thiết bị</option>
                                </select>
                            </c:if>
                            <button class="staff-filter-button">Tìm kiếm</button>
                            <a class="staff-clear" href="${home}?tab=${tab}">Xóa bộ lọc</a>
                        </form>
                    </section>
                    <section class="staff-panel staff-table-panel" aria-label="Danh sách">
                        <div class="staff-table-scroll" tabindex="0">
                            <table class="staff-table">
                                <thead><tr>
                                        <th>Mã</th><th>Khách hàng</th>
                                            <c:choose>
                                                    <c:when test="${history}"><th>Nguồn</th><th>Mã đơn</th><th>Loại</th><th>Biến động</th><th>Số dư sau</th><th>Thời gian</th></c:when>
                                            <c:otherwise><th>Điện thoại</th><th>Vai trò</th><th>Hiện có</th><th>Đã tích</th><th>Đã đổi</th><th>Tra cứu</th></c:otherwise>
                                            </c:choose>
                                    </tr></thead>
                                <tbody>
                                    <c:forEach var="r" items="${entries}">
                                        <tr>
                                            <td class="staff-id">#${history ? r.transaction_id : r.user_id}</td>
                                            <td class="staff-name"><c:out value="${r.full_name}"/></td>
                                            <c:choose>
                                                <c:when test="${history}">
                                                    <td>${r.source_name}</td><td><c:out value="${r.code}"/></td>
                                                    <td title="<c:out value='${r.description}'/>">${kinds[r.transaction_type]}</td>
                                                    <td class="font-bold ${r.points_change gt 0 ? 'text-emerald-700' : 'text-rose-700'}">${r.points_change gt 0 ? '+' : ''}${r.points_change}</td>
                                                    <td>${r.balance_after}</td><td class="staff-date">${r.event_time}</td>
                                                </c:when>
                                                <c:otherwise>
                                                    <td><c:out value="${r.phone}"/></td><td>${r.role == 'FAMILY' ? 'Family' : 'Elderly'}</td>
                                                    <td class="font-bold text-brand-700">${r.loyalty_points}</td><td>${r.earned}</td><td>${r.redeemed}</td>
                                                    <td><a class="font-semibold text-brand-700 hover:underline" href="${home}?tab=history&amp;customer=${r.user_id}">Xem lịch sử</a></td>
                                                </c:otherwise>
                                            </c:choose>
                                        </tr>
                                    </c:forEach>
                                    <c:if test="${empty entries}"><tr><td colspan="8" class="staff-empty">Chưa có dữ liệu phù hợp.</td></tr></c:if>
                                    </tbody>
                                </table>
                            </div>
                        <manager:pagination pagination="${pagination}" filterUrl="${filterUrl}"/>
                    </section>
                </c:otherwise>
            </c:choose>
        </main>
        <%@ include file="/WEB-INF/jspf/footer.jspf" %>
    </body>
</html>
