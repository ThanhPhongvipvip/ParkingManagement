package controller;

import dal.UserDAO;
import model.User;
import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

public class LoginController extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        String user = request.getParameter("username");
        String pass = request.getParameter("password");
        if (user != null) {
            user = user.trim();
        }

        try (UserDAO dao = new UserDAO()) {
            User account = dao.checkLogin(user, pass);

            if (account == null) {
                request.setAttribute("error", "Tài khoản hoặc mật khẩu không chính xác, hoặc tài khoản đã bị khóa!");
                request.getRequestDispatcher("login.jsp").forward(request, response);
                return;
            }

            int role = account.getRoleID();
            if (role == 1 || role == 2) {
                HttpSession session = request.getSession();
                session.setAttribute("account", account);
                response.sendRedirect("admin-dashboard");
            } else if (role == 3) {
                HttpSession session = request.getSession();
                session.setAttribute("account", account);
                response.sendRedirect("customer-dashboard");
            } else {
                request.setAttribute("error", "Vai trò tài khoản không hợp lệ!");
                request.getRequestDispatcher("login.jsp").forward(request, response);
            }
        }
    }
}