package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;
import dal.RevenueDAO;
import model.RevenueLog;
import model.User;

public class RevenueController extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User account = (session != null) ? (User) session.getAttribute("account") : null;
        if (account == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (account.getRoleID() != 1) {
            response.sendRedirect(request.getContextPath() + "/admin-dashboard");
            return;
        }

        String fromDate = request.getParameter("fromDate");
        String toDate = request.getParameter("toDate");

        try (RevenueDAO dao = new RevenueDAO()) {
            double ticketRevenue = dao.getRevenueByType("Ticket", fromDate, toDate);
            double monthlyRevenue = dao.getRevenueByType("Monthly", fromDate, toDate);
            double totalRevenue = ticketRevenue + monthlyRevenue;
            List<RevenueLog> logs = dao.getRevenueLogs(fromDate, toDate);

            request.setAttribute("ticketRevenue", ticketRevenue);
            request.setAttribute("monthlyRevenue", monthlyRevenue);
            request.setAttribute("totalRevenue", totalRevenue);
            request.setAttribute("revenueLogs", logs);
        }

        request.getRequestDispatcher("views/revenue.jsp").forward(request, response);
    }
}