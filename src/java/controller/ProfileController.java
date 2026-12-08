/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller;

import dal.UserDAO;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.util.Set;
import model.User;

/**
 *
 * @author myniy
 */
@MultipartConfig(fileSizeThreshold = 1024 * 1024 * 2, maxFileSize = 1024 * 1024 * 5, maxRequestSize = 1024 * 1024 * 10)
public class ProfileController extends HttpServlet {

    private static final long OTP_TTL_MS = 5 * 60 * 1000L;
    private static final Set<String> ALLOWED_EXTS = Set.of(".jpg", ".jpeg", ".png", ".webp");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User account = (session != null) ? (User) session.getAttribute("account") : null;
        if (account == null || (account.getRoleID() != 1 && account.getRoleID() != 2 && account.getRoleID() != 3)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.getRequestDispatcher("/views/profile.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        HttpSession session = request.getSession(false);
        User account = (session != null) ? (User) session.getAttribute("account") : null;
        String action = request.getParameter("action");
        boolean isAjax = "uploadAvatar".equals(action) || "sendVerifyOTP".equals(action) || "confirmVerifyOTP".equals(action);

        if (account == null || (account.getRoleID() != 1 && account.getRoleID() != 2 && account.getRoleID() != 3)) {
            if (isAjax) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("text/plain;charset=UTF-8");
                response.getWriter().write("Phiên đăng nhập đã hết hạn!");
            } else {
                response.sendRedirect(request.getContextPath() + "/login");
            }
            return;
        }

        try (UserDAO dao = new UserDAO()) {
            if ("updateInfo".equals(action)) {
                String fullName = request.getParameter("fullName");
                String phoneNumber = request.getParameter("phoneNumber");
                String email = request.getParameter("email");
                String dob = request.getParameter("dateOfBirth");

                fullName = fullName != null ? fullName.trim() : "";
                phoneNumber = phoneNumber != null ? phoneNumber.trim() : "";
                email = email != null ? email.trim() : "";
                dob = dob != null ? dob.trim() : "";

                if (fullName.isEmpty() || email.isEmpty()) {
                    request.setAttribute("msgError", "Họ tên và Email không được để trống!");
                    request.getRequestDispatcher("/views/profile.jsp").forward(request, response);
                    return;
                }

                java.sql.Date parsedDob = null;
                if (!dob.isEmpty()) {
                    try {
                        parsedDob = java.sql.Date.valueOf(dob);
                    } catch (IllegalArgumentException ex) {
                        request.setAttribute("msgError", "Ngày sinh không hợp lệ!");
                        request.getRequestDispatcher("/views/profile.jsp").forward(request, response);
                        return;
                    }
                }

                if (dao.isEmailVerifiedByOther(email, account.getUserID())) {
                    request.setAttribute("msgError", "Email này đã được xác nhận bảo mật bởi một tài khoản khác!");
                    request.getRequestDispatcher("/views/profile.jsp").forward(request, response);
                    return;
                }

                dao.clearUnverifiedSquatter(email);

                boolean currentVerifiedStatus = account.isEmailVerified();
                if (account.getEmail() == null || !account.getEmail().equalsIgnoreCase(email)) {
                    currentVerifiedStatus = false;
                }

                if (dao.updateProfile(account.getUserID(), fullName, phoneNumber, email, dob, currentVerifiedStatus)) {
                    account.setFullName(fullName);
                    account.setPhoneNumber(phoneNumber);
                    account.setEmail(email);
                    account.setDateOfBirth(parsedDob);
                    account.setEmailVerified(currentVerifiedStatus);

                    session.setAttribute("account", account);
                    request.setAttribute("msgSuccess", "Cập nhật thông tin thành công!");
                } else {
                    request.setAttribute("msgError", "Cập nhật thông tin thất bại! Email có thể đã tồn tại.");
                }
            } else if ("uploadAvatar".equals(action)) {
                response.setContentType("text/plain;charset=UTF-8");
                try {
                    Part filePart = request.getPart("avatarFile");
                    if (filePart == null || filePart.getSubmittedFileName() == null || filePart.getSubmittedFileName().isEmpty()) {
                        response.getWriter().write("Vui lòng chọn tệp ảnh hợp lệ!");
                        return;
                    }
                    String submittedName = Paths.get(filePart.getSubmittedFileName()).getFileName().toString();
                    int dotIdx = submittedName.lastIndexOf('.');
                    String ext = dotIdx >= 0 ? submittedName.substring(dotIdx).toLowerCase() : "";
                    String contentType = filePart.getContentType();

                    if (!ALLOWED_EXTS.contains(ext) || contentType == null || !contentType.startsWith("image/")) {
                        response.getWriter().write("Chỉ hỗ trợ tệp ảnh JPG, PNG hoặc WEBP!");
                        return;
                    }

                    String realRoot = request.getServletContext().getRealPath("");
                    if (realRoot == null) {
                        response.getWriter().write("Máy chủ không hỗ trợ lưu tệp cục bộ!");
                        return;
                    }
                    String uploadPath = realRoot + File.separator + "images" + File.separator + "avatars";
                    File uploadDir = new File(uploadPath);
                    if (!uploadDir.exists()) {
                        uploadDir.mkdirs();
                    }

                    String saveFileName = account.getUserID() + "_" + System.currentTimeMillis() + ext;
                    filePart.write(uploadPath + File.separator + saveFileName);

                    String dbAvatarPath = "images/avatars/" + saveFileName;
                    if (dao.updateAvatar(account.getUserID(), dbAvatarPath)) {
                        account.setAvatar(dbAvatarPath);
                        session.setAttribute("account", account);
                        session.setAttribute("profileMsgSuccess", "Cập nhật ảnh đại diện thành công!");
                        response.getWriter().write("success");
                    } else {
                        response.getWriter().write("Lỗi cập nhật ảnh đại diện vào CSDL!");
                    }
                } catch (Exception e) {
                    response.getWriter().write("Lỗi khi tải ảnh lên: " + e.getMessage());
                }
                return;
            } else if ("changePassword".equals(action)) {
                String oldPass = request.getParameter("oldPassword");
                String newPass = request.getParameter("newPassword");
                String confirmPass = request.getParameter("confirmPassword");

                if (oldPass == null || newPass == null || confirmPass == null || newPass.trim().isEmpty()) {
                    request.setAttribute("msgError", "Vui lòng nhập đầy đủ thông tin mật khẩu!");
                } else if (!newPass.equals(confirmPass)) {
                    request.setAttribute("msgError", "Mật khẩu xác nhận không khớp!");
                } else if (dao.changePassword(account.getUserID(), oldPass, newPass)) {
                    account.setPasswordHash(newPass);
                    session.setAttribute("account", account);
                    request.setAttribute("msgSuccess", "Đổi mật khẩu thành công!");
                } else {
                    request.setAttribute("msgError", "Mật khẩu cũ không chính xác!");
                }
            } else if ("sendVerifyOTP".equals(action)) {
                response.setContentType("text/plain;charset=UTF-8");
                if (account.getEmail() == null || account.getEmail().trim().isEmpty()) {
                    response.getWriter().write("Vui lòng cập nhật Email trước khi xác nhận!");
                    return;
                }
                String otp = String.format("%06d", new SecureRandom().nextInt(1000000));
                session.setAttribute("verify_otp", otp);
                session.setAttribute("verify_otp_expiry", System.currentTimeMillis() + OTP_TTL_MS);

                if (util.EmailUtil.sendVerificationOTP(account.getEmail(), otp)) {
                    response.getWriter().write("success");
                } else {
                    response.getWriter().write("Lỗi hệ thống khi gửi email!");
                }
                return;
            } else if ("confirmVerifyOTP".equals(action)) {
                response.setContentType("text/plain;charset=UTF-8");
                String inputOtp = request.getParameter("otp");
                inputOtp = inputOtp != null ? inputOtp.trim() : "";
                String sessionOtp = (String) session.getAttribute("verify_otp");
                Long expiry = (Long) session.getAttribute("verify_otp_expiry");

                if (sessionOtp != null && expiry != null && System.currentTimeMillis() <= expiry && sessionOtp.equals(inputOtp)) {
                    if (dao.markEmailVerified(account.getUserID())) {
                        account.setEmailVerified(true);
                        session.setAttribute("account", account);
                        session.removeAttribute("verify_otp");
                        session.removeAttribute("verify_otp_expiry");
                        response.getWriter().write("success");
                    } else {
                        response.getWriter().write("Lỗi cập nhật CSDL!");
                    }
                } else {
                    response.getWriter().write("Mã OTP không chính xác hoặc đã hết hạn!");
                }
                return;
            }
        }

        request.getRequestDispatcher("/views/profile.jsp").forward(request, response);
    }

    @Override
    public String getServletInfo() {
        return "Short description";
    }

}
