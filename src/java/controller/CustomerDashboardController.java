package controller;

import dal.MonthlyPassDAO;
import dal.TicketDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;
import model.MonthlyPassDTO;
import model.TransactionDTO;
import model.User;

public class CustomerDashboardController extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User account = (session != null) ? (User) session.getAttribute("account") : null;
        if (account == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (account.getRoleID() != 3) {
            response.sendRedirect(request.getContextPath() + "/admin-dashboard");
            return;
        }

        try (MonthlyPassDAO passDAO = new MonthlyPassDAO();
             TicketDAO ticketDAO = new TicketDAO()) {
            List<MonthlyPassDTO> myPasses = passDAO.getPassesByUserId(account.getUserID());
            List<TransactionDTO> myTransactions = ticketDAO.getTransactionsByUserId(account.getUserID());
            long activeCount = myPasses.stream().filter(p -> !"Expired".equals(p.getStatusBadge())).count();
            long parkedCount = myTransactions.stream().filter(t -> "Active".equals(t.getStatus())).count();

            request.setAttribute("myPasses", myPasses);
            request.setAttribute("myTransactions", myTransactions);
            request.setAttribute("activeCount", activeCount);
            request.setAttribute("parkedCount", parkedCount);
        }

        request.getRequestDispatcher("/views/customer-dashboard.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }
}
