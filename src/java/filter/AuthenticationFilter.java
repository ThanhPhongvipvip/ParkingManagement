/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Filter.java to edit this template
 */
package filter;

import java.io.IOException;
import java.util.Map;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.User;

public class AuthenticationFilter implements Filter {

    private static final Map<String, String> JSP_TO_CONTROLLER = Map.of(
            "admin-dashboard.jsp", "/admin-dashboard",
            "parking-map.jsp", "/parking-map",
            "monthly-ticket.jsp", "/monthly-ticket",
            "transactions.jsp", "/transactions",
            "revenue.jsp", "/revenue",
            "staff.jsp", "/staff",
            "profile.jsp", "/profile",
            "customer-dashboard.jsp", "/customer-dashboard"
    );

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

        // Điều hướng các request truy cập thẳng /views/*.jsp về Controller tương ứng
        String jspName = uri.substring(uri.lastIndexOf('/') + 1);
        String target = JSP_TO_CONTROLLER.get(jspName);
        if (target != null) {
            res.sendRedirect(req.getContextPath() + target);
            return;
        }
        res.sendRedirect(req.getContextPath() + (account.getRoleID() == 3 ? "/customer-dashboard" : "/admin-dashboard"));
    }
}
