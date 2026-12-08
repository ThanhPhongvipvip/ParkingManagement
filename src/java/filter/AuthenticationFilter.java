/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Filter.java to edit this template
 */
package filter;

import java.io.IOException;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.User;

/**
 *
 * @author ZunzZunn
 */
public class AuthenticationFilter implements Filter {

    /**
     *
     * @param request The servlet request we are processing
     * @param response The servlet response we are creating
     * @param chain The filter chain we are processing
     *
     * @exception IOException if an input/output error occurs
     * @exception ServletException if a servlet error occurs
     */
    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
            FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String uri = req.getRequestURI();
        if (uri.endsWith("login.jsp")) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(false);
        User account = (session != null) ? (User) session.getAttribute("account") : null;

        if (account == null || (account.getRoleID() != 1 && account.getRoleID() != 2 && account.getRoleID() != 3)) {
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        // Khách hàng (role 3) chỉ được truy cập customer-dashboard.jsp và profile.jsp
        if (account.getRoleID() == 3 && !uri.endsWith("/customer-dashboard.jsp") && !uri.endsWith("/profile.jsp")) {
            res.sendRedirect(req.getContextPath() + "/customer-dashboard");
            return;
        }

        // Chặn Staff (role 2) truy cập trực tiếp JSP dành riêng cho Admin
        if (account.getRoleID() != 1 && (uri.endsWith("/staff.jsp") || uri.endsWith("/revenue.jsp"))) {
            res.sendRedirect(req.getContextPath() + "/admin-dashboard");
            return;
        }

        chain.doFilter(request, response);
    }
}
