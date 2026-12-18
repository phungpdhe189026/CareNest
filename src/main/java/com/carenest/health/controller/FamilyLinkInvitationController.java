package com.carenest.health.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.health.dto.FamilyLinkInvitationDTO;
import com.carenest.health.service.FamilyLinkInvitationService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/**
 * Bộ điều khiển theo mô hình MVC cho luồng xin phép chia sẻ hồ sơ giữa người thân và người cao tuổi.
 *
 * <p>Khi truy cập {@code /family/links}, trang hiển thị lời mời người thân đã gửi;
 * khi truy cập {@code /elderly/links}, trang hiển thị lời mời đang chờ và quyền chia sẻ hiện có.
 * Hai đường dẫn dùng hai JSP riêng để mỗi vai trò chỉ thấy thao tác của mình.</p>
 *
 * <p>Khi nhận biểu mẫu, bộ điều khiển kiểm tra đồng thời vai trò, đường dẫn và giá trị thao tác trước khi gọi
 * Service: FAMILY có thể mời hoặc hủy lời mời; ELDERLY có thể chấp nhận, từ chối
 * hoặc thu hồi quyền. ID được chuyển thành số và Service/DAO tiếp tục kiểm tra
 * trạng thái cùng chủ sở hữu trước khi cập nhật dữ liệu.</p>
 *
 * <p>Bộ điều khiển điều phối yêu cầu và phản hồi; quy tắc nghiệp vụ nằm ở tầng Service,
 * còn các câu SQL và giao dịch cơ sở dữ liệu nằm ở tầng DAO.</p>
 */
@WebServlet(name = "FamilyLinkInvitationController", urlPatterns = {"/elderly/links", "/family/links"})
public class FamilyLinkInvitationController extends HttpServlet {
    private final FamilyLinkInvitationService service = new FamilyLinkInvitationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Mọi trang kết nối đều yêu cầu người dùng đã đăng nhập.
        // Bước 1: lấy tài khoản đã được AuthFilter đặt trong session; không nhận userId/role từ URL.
        UserSessionDTO user = currentUser(request, response);
        // currentUser chuyển người chưa đăng nhập tới trang login; không tiếp tục nạp dữ liệu.
        if (user == null) return;
        try {
            // Chọn đúng màn hình bằng cả role và servlet path để không dùng nhầm JSP giữa hai vai trò.
            if ("ELDERLY".equals(user.getRole()) && "/elderly/links".equals(request.getServletPath())) {
                // Người cao tuổi xem lời mời đang chờ và người thân đang có quyền chia sẻ.
                List<FamilyLinkInvitationDTO> invitations = service.pendingForElderly(user.getUserId());
                // Đưa các lời mời đang chờ vào request để JSP hiển thị nút chấp nhận/từ chối.
                request.setAttribute("invitations", invitations);
                // Lời mời đã chấp thuận hiện thành quan hệ chia sẻ và cần dữ liệu riêng để hiện nút thu hồi.
                request.setAttribute("activeShare", service.activeShareForElderly(user.getUserId()));
                // Chuyển tiếp cùng yêu cầu nên giữ được dữ liệu vừa nạp; JSP chỉ dựng trang, không truy cập cơ sở dữ liệu.
                request.getRequestDispatcher("/WEB-INF/views/elderly/links.jsp").forward(request, response);
            } else if ("FAMILY".equals(user.getRole()) && "/family/links".equals(request.getServletPath())) {
                // Người thân xem các lời mời họ đã gửi và trạng thái từng lời mời.
                // Chỉ lấy lịch sử lời mời của FAMILY đang đăng nhập, không dùng ID do trình duyệt gửi lên.
                request.setAttribute("invitations", service.sentByFamily(user.getUserId()));
                request.getRequestDispatcher("/WEB-INF/views/family/links.jsp").forward(request, response);
            } else {
                // Đăng nhập không có nghĩa được vào mọi route; sai role hoặc sai URL thì từ chối.
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
            }
        } catch (SQLException e) {
            throw new ServletException("Unable to load family link invitations", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Dữ liệu nhập có thể có tiếng Việt; đặt encoding trước khi đọc parameter.
        // Thiết lập UTF-8 trước khi đọc parameter để tên/số liệu tiếng Việt không bị lỗi mã hóa.
        request.setCharacterEncoding("UTF-8");
        UserSessionDTO user = currentUser(request, response);
        if (user == null) return;
        // Cùng servlet nhận dữ liệu từ hai màn hình; đường dẫn xác định nhánh nghiệp vụ cần xử lý.
        String path = request.getServletPath();
        try {
            if ("FAMILY".equals(user.getRole()) && "/family/links".equals(path)) {
<<<<<<< Updated upstream
=======
                // Giá trị thao tác đến từ ô ẩn của biểu mẫu; chỉ cho phép đúng các lựa chọn giao diện cung cấp.
                String action = request.getParameter("action");
                if ("cancel".equals(action)) {
                    // Đổi mã lời mời sang số tại lớp HTTP; Service/DAO còn xác minh lời mời thuộc người gửi và đang chờ.
                    int invitationId = Integer.parseInt(request.getParameter("invitationId"));
                    String result = service.cancel(invitationId, user.getUserId());
                    // Chuyển hướng sau khi nhận biểu mẫu để tải lại không gửi lặp yêu cầu hủy lời mời.
                    response.sendRedirect(request.getContextPath() + "/family/links?result=" + result);
                    return;
                }
                if (!"invite".equals(action)) {
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST);
                    return;
                }
>>>>>>> Stashed changes
                // Người thân gửi lời mời bằng số điện thoại tài khoản người cao tuổi.
                // Tầng nghiệp vụ chuẩn hóa/kiểm tra số điện thoại; tầng dữ liệu tìm tài khoản đích và tạo lời mời.
                String result = service.invite(user.getUserId(), request.getParameter("phone"));
                response.sendRedirect(request.getContextPath() + "/family/links?result=" + result);
                return;
            }
            if ("ELDERLY".equals(user.getRole()) && "/elderly/links".equals(path)) {
                String action = request.getParameter("action");
                if ("revoke".equals(action)) {
                    // Người cao tuổi chủ động thu hồi quyền xem đã cấp cho người thân.
                    // userId lấy từ session xác định người cao tuổi được thu hồi quyền chia sẻ.
                    String result = service.revokeShare(user.getUserId());
                    response.sendRedirect(request.getContextPath() + "/elderly/links?result=" + result);
                    return;
                }
                if (!"accept".equals(action) && !"decline".equals(action)) {
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST);
                    return;
                }
                // Chỉ chấp nhận hai lựa chọn được hiển thị trên form; action lạ không bị hiểu thành từ chối.
                // Không coi action bất kỳ là từ chối; phía trên chỉ cho qua accept hoặc decline.
                int invitationId = Integer.parseInt(request.getParameter("invitationId"));
                boolean accept = "accept".equals(action);
                // Service/DAO xác minh người nhận, ID và trạng thái PENDING trước khi đổi trạng thái.
                String result = service.respond(invitationId, user.getUserId(), accept);
                response.sendRedirect(request.getContextPath() + "/elderly/links?result=" + result);
                return;
            }
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            // ID thiếu hoặc sai định dạng: quay lại màn hình hiện tại với thông báo không tìm thấy.
            response.sendRedirect(request.getContextPath() + path + "?result=notFound");
        } catch (SQLException e) {
            // Giữ nguyên nguyên nhân SQL để servlet container ghi đủ lỗi và stack trace.
            throw new ServletException("Unable to update family link invitation", e);
        }
    }

    private UserSessionDTO currentUser(HttpServletRequest request, HttpServletResponse response) throws IOException {
        // Lấy thông tin đăng nhập đã được AuthFilter lưu trong session.
        // getSession(false) không tạo session mới; chỉ chấp nhận session đã qua đăng nhập.
        Object value = request.getSession(false) == null ? null
                : request.getSession(false).getAttribute("currentUser");
        if (value instanceof UserSessionDTO user) return user;
        // Chưa đăng nhập thì chuyển đến form login.
        response.sendRedirect(request.getContextPath() + "/login");
        return null;
    }
}
