package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import dal.UserDAO; 
import model.User;

public class StaffController extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        User account = (User) request.getSession().getAttribute("account");
        if (account == null || account.getRoleID() != 1) {
            response.sendRedirect(request.getContextPath() + "/admin-dashboard");
            return;
        }

        try (UserDAO dao = new UserDAO()) {
            List<User> staffList = dao.getAllStaff(); 
            request.setAttribute("staffList", staffList);
        }
        request.getRequestDispatcher("views/staff.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        User account = (User) request.getSession().getAttribute("account");
        if (account == null || account.getRoleID() != 1) {
            response.sendRedirect(request.getContextPath() + "/admin-dashboard");
            return;
        }

        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");

        try (UserDAO dao = new UserDAO()) {
            if ("add".equals(action)) {
                String fullName = request.getParameter("fullName");
                String username = request.getParameter("username");
                String password = request.getParameter("password"); 
                String phoneNumber = request.getParameter("phoneNumber");
                String email = request.getParameter("email");
                int roleId = Integer.parseInt(request.getParameter("roleId"));

                fullName = fullName != null ? fullName.trim() : "";
                username = username != null ? username.trim() : "";
                phoneNumber = phoneNumber != null ? phoneNumber.trim() : "";
                email = email != null ? email.trim() : "";

                if (fullName.isEmpty() || username.isEmpty() || password == null || password.trim().isEmpty() || email.isEmpty()) {
                    request.getSession().setAttribute("dbMessage", "Vui lòng nhập đầy đủ thông tin bắt buộc!");
                } else {
                    String result = dao.addStaff(fullName, username, password, phoneNumber, email, roleId);
                    if (!"SUCCESS".equals(result)) {
                        if (result.contains("Violation of UNIQUE KEY constraint") || result.contains("duplicate key")) {
                            request.getSession().setAttribute("dbMessage", "Lỗi: Tên đăng nhập hoặc Email này đã tồn tại trong hệ thống!");
                        } else {
                            request.getSession().setAttribute("dbMessage", "Lỗi hệ thống: " + result);
                        }
                    } else {
                        request.getSession().setAttribute("dbMessage", "Thêm nhân viên thành công!");
                    }
                }
            } else if ("edit".equals(action)) {
                int staffId = Integer.parseInt(request.getParameter("staffId"));
                String fullName = request.getParameter("fullName");
                String phoneNumber = request.getParameter("phoneNumber");
                String email = request.getParameter("email");
                int roleId = Integer.parseInt(request.getParameter("roleId"));

                fullName = fullName != null ? fullName.trim() : "";
                phoneNumber = phoneNumber != null ? phoneNumber.trim() : "";
                email = email != null ? email.trim() : "";

                if (fullName.isEmpty() || email.isEmpty()) {
                    request.getSession().setAttribute("dbMessage", "Họ tên và Email không được để trống!");
                } else if (staffId == account.getUserID() && roleId != 1) {
                    request.getSession().setAttribute("dbMessage", "Không thể tự hạ quyền tài khoản Quản trị viên đang đăng nhập!");
                } else {
                    String result = dao.updateStaff(staffId, fullName, phoneNumber, email, roleId);
                    if ("SUCCESS".equals(result)) {
                        if (staffId == account.getUserID()) {
                            account.setFullName(fullName);
                            account.setPhoneNumber(phoneNumber);
                            account.setEmail(email);
                            request.getSession().setAttribute("account", account);
                        }
                        request.getSession().setAttribute("dbMessage", "Cập nhật thông tin thành công!");
                    } else {
                        request.getSession().setAttribute("dbMessage", "Lỗi: " + result);
                    }
                }
            } else if ("toggleStatus".equals(action)) {
                int staffId = Integer.parseInt(request.getParameter("staffId"));
                if (staffId == account.getUserID()) {
                    request.getSession().setAttribute("dbMessage", "Không thể tự khóa tài khoản đang đăng nhập!");
                } else {
                    boolean currentStatus = Boolean.parseBoolean(request.getParameter("currentStatus"));
                    if (dao.toggleStaffStatus(staffId, !currentStatus)) {
                        request.getSession().setAttribute("dbMessage", "Đã thay đổi trạng thái tài khoản!");
                    } else {
                        request.getSession().setAttribute("dbMessage", "Lỗi: Không thể thay đổi trạng thái tài khoản!");
                    }
                }
            } else if ("delete".equals(action)) {
                int staffId = Integer.parseInt(request.getParameter("staffId"));
                if (staffId == account.getUserID()) {
                    request.getSession().setAttribute("dbMessage", "Không thể tự xóa tài khoản đang đăng nhập!");
                } else {
                    String result = dao.deleteStaff(staffId);
                    if ("SUCCESS".equals(result)) {
                        request.getSession().setAttribute("dbMessage", "Đã xóa nhân viên thành công!");
                    } else if ("FK_CONSTRAINT".equals(result)) {
                        request.getSession().setAttribute("dbMessage", "Không thể xóa nhân viên đã có lịch sử giao dịch (hãy dùng chức năng Khóa tài khoản)!");
                    } else {
                        request.getSession().setAttribute("dbMessage", "Lỗi: " + result);
                    }
                }
            }
        } catch (NumberFormatException e) {
            request.getSession().setAttribute("dbMessage", "Dữ liệu yêu cầu không hợp lệ!");
        }

        response.sendRedirect("staff");
    }
}