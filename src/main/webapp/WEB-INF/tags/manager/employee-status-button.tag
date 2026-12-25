<%@ tag pageEncoding="UTF-8" body-content="empty" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ attribute name="fullName" required="true" %>
<button type="button" class="staff-status-action" data-employee-open="employeeStatusModal" aria-haspopup="dialog"
        aria-label="Đổi trạng thái nhân viên <c:out value='${fullName}'/>">Đổi trạng thái</button>
