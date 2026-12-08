/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
 */
package controller;

import dal.UserDAO;
import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.security.SecureRandom;
import util.EmailUtil;

/**
 *
 * @author myniy
 */
public class ForgotPasswordController extends HttpServlet {

    private static final long OTP_TTL_MS = 5 * 60 * 1000L;
    private static final int MAX_OTP_ATTEMPTS = 5;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendRedirect(request.getContextPath() + "/login");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/plain;charset=UTF-8");
        String action = request.getParameter("action");
        HttpSession session = request.getSession();

        try (UserDAO dao = new UserDAO()) {
            if ("sendOTP".equals(action)) {
                String username = request.getParameter("username");
                String email = request.getParameter("email");
                username = username != null ? username.trim() : "";
                email = email != null ? email.trim() : "";

                int checkStatus = dao.checkUserEmail(username, email);

                if (checkStatus == 1) {
                    String otp = String.format("%06d", new SecureRandom().nextInt(1000000));
                    session.setAttribute("reset_otp", otp);
                    session.setAttribute("reset_username", username);
                    session.setAttribute("reset_otp_expiry", System.currentTimeMillis() + OTP_TTL_MS);
                    session.setAttribute("reset_otp_attempts", 0);

                    if (EmailUtil.sendOTP(email, otp)) {
                        response.getWriter().write("success");
                    } else {
                        response.getWriter().write("Lỗi hệ thống khi gửi mail!");
                    }
                } else if (checkStatus == 0) {
                    response.getWriter().write("Email này chưa được xác minh bảo mật! Không thể dùng để khôi phục mật khẩu.");
                } else {
                    response.getWriter().write("Tên đăng nhập hoặc Email không đúng!");
                }
            } else if ("verifyAndReset".equals(action)) {
                String inputOtp = request.getParameter("otp");
                String newPass = request.getParameter("newPassword");
                inputOtp = inputOtp != null ? inputOtp.trim() : "";

                if (inputOtp.isEmpty() || newPass == null || newPass.trim().isEmpty()) {
                    response.getWriter().write("Vui lòng nhập đầy đủ mã OTP và mật khẩu mới!");
                    return;
                }

                String sessionOtp = (String) session.getAttribute("reset_otp");
                String sessionUsername = (String) session.getAttribute("reset_username");
                Long expiry = (Long) session.getAttribute("reset_otp_expiry");
                Integer attempts = (Integer) session.getAttribute("reset_otp_attempts");

                if (sessionOtp == null || sessionUsername == null || expiry == null || System.currentTimeMillis() > expiry) {
                    session.removeAttribute("reset_otp");
                    session.removeAttribute("reset_otp_expiry");
                    response.getWriter().write("Mã OTP không chính xác hoặc đã hết hạn!");
                    return;
                }

                if (attempts != null && attempts >= MAX_OTP_ATTEMPTS) {
                    session.removeAttribute("reset_otp");
                    session.removeAttribute("reset_otp_expiry");
                    response.getWriter().write("Bạn đã nhập sai quá số lần cho phép. Vui lòng gửi lại mã OTP!");
                    return;
                }

                if (sessionOtp.equals(inputOtp)) {
                    if (dao.resetPassword(sessionUsername, newPass)) {
                        session.invalidate();
                        response.getWriter().write("success");
                    } else {
                        response.getWriter().write("Lỗi cập nhật mật khẩu!");
                    }
                } else {
                    session.setAttribute("reset_otp_attempts", (attempts == null ? 0 : attempts) + 1);
                    response.getWriter().write("Mã OTP không chính xác hoặc đã hết hạn!");
                }
            }
        }
    }

    @Override
    public String getServletInfo() {
        return "Short description";
    }

}
