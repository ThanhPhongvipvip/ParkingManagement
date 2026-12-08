/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dal;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.RevenueLog;

public class RevenueDAO extends DBContext {

    private java.sql.Date parseDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }
        try {
            return java.sql.Date.valueOf(dateStr.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public double getRevenueByType(String type, String fromDate, String toDate) {
        if (connection == null) {
            return 0;
        }
        java.sql.Date from = parseDate(fromDate);
        java.sql.Date to = parseDate(toDate);
        boolean hasInvalidFilter = (fromDate != null && !fromDate.trim().isEmpty() && from == null)
                || (toDate != null && !toDate.trim().isEmpty() && to == null);
        if (hasInvalidFilter) {
            return 0;
        }

        StringBuilder sql = new StringBuilder();
        List<java.sql.Date> params = new ArrayList<>();
        if ("Ticket".equals(type)) {
            sql.append("SELECT COALESCE(SUM(TotalFee), 0) AS Total FROM Tickets WHERE Status = 'Completed'");
            if (from != null) {
                sql.append(" AND CAST(CheckOutTime AS DATE) >= ?");
                params.add(from);
            }
            if (to != null) {
                sql.append(" AND CAST(CheckOutTime AS DATE) <= ?");
                params.add(to);
            }
        } else {
            sql.append("SELECT COALESCE(SUM(Amount), 0) AS Total FROM MonthlyPassPayments WHERE 1=1");
            if (from != null) {
                sql.append(" AND CAST(CreatedAt AS DATE) >= ?");
                params.add(from);
            }
            if (to != null) {
                sql.append(" AND CAST(CreatedAt AS DATE) <= ?");
                params.add(to);
            }
        }

        try (PreparedStatement st = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                st.setDate(i + 1, params.get(i));
            }
            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("Total");
                }
            }
        } catch (SQLException e) {
            System.out.println("Lỗi tính doanh thu " + type + ": " + e.getMessage());
        }
        return 0;
    }

    public List<RevenueLog> getRevenueLogs(String fromDate, String toDate) {
        List<RevenueLog> logs = new ArrayList<>();
        if (connection == null) {
            return logs;
        }
        java.sql.Date from = parseDate(fromDate);
        java.sql.Date to = parseDate(toDate);
        boolean hasInvalidFilter = (fromDate != null && !fromDate.trim().isEmpty() && from == null)
                || (toDate != null && !toDate.trim().isEmpty() && to == null);
        if (hasInvalidFilter) {
            return logs;
        }

        List<java.sql.Date> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT CAST(t.TicketID AS VARCHAR(20)) AS ID, t.CheckOutTime AS Time, 'Ticket' AS Type, ")
           .append("N'Thu phí đỗ xe: ' + t.LicensePlate AS DescText, t.TotalFee AS Amount ")
           .append("FROM Tickets t WHERE t.Status = 'Completed' AND t.TotalFee > 0");
        if (from != null) {
            sql.append(" AND CAST(t.CheckOutTime AS DATE) >= ?");
            params.add(from);
        }
        if (to != null) {
            sql.append(" AND CAST(t.CheckOutTime AS DATE) <= ?");
            params.add(to);
        }

        sql.append(" UNION ALL ");

        sql.append("SELECT CAST(p.PaymentID AS VARCHAR(20)) AS ID, p.CreatedAt AS Time, 'Monthly' AS Type, ")
           .append("CASE WHEN p.PaymentType = 'Renew' ")
           .append("THEN N'Gia hạn vé tháng (' + CAST(p.DurationMonths AS VARCHAR(10)) + N' tháng): ' ")
           .append("ELSE N'Đăng ký vé tháng (' + CAST(p.DurationMonths AS VARCHAR(10)) + N' tháng): ' END + m.LicensePlate AS DescText, ")
           .append("p.Amount AS Amount ")
           .append("FROM MonthlyPassPayments p JOIN MonthlyPasses m ON p.PassID = m.PassID WHERE 1=1");
        if (from != null) {
            sql.append(" AND CAST(p.CreatedAt AS DATE) >= ?");
            params.add(from);
        }
        if (to != null) {
            sql.append(" AND CAST(p.CreatedAt AS DATE) <= ?");
            params.add(to);
        }

        sql.append(" ORDER BY Time DESC");

        try (PreparedStatement st = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                st.setDate(i + 1, params.get(i));
            }
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    logs.add(new RevenueLog(
                            rs.getString("ID"),
                            rs.getTimestamp("Time"),
                            rs.getString("Type"),
                            rs.getString("DescText"),
                            rs.getDouble("Amount")
                    ));
                }
            }
        } catch (SQLException e) {
            System.out.println("Lỗi getRevenueLogs: " + e.getMessage());
        }

        return logs;
    }
}