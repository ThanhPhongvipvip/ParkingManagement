/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.SlotDTO;
import model.TransactionDTO;

/**
 *
 * @author ZunzZunn
 */
public class TicketDAO extends DBContext {

    private static final String TRANSACTION_SELECT =
            "SELECT t.LicensePlate, vt.TypeName, ps.SlotCode, t.CheckInTime, t.CheckOutTime, t.Status, "
            + "COALESCE(u.FullName, u2.FullName) AS CustomerName, "
            + "COALESCE(u.PhoneNumber, u2.PhoneNumber) AS CustomerPhone "
            + "FROM Tickets t "
            + "JOIN VehicleTypes vt ON t.TypeID = vt.TypeID "
            + "JOIN ParkingSlots ps ON t.SlotID = ps.SlotID "
            + "LEFT JOIN RegisteredVehicles rv ON t.LicensePlate = rv.LicensePlate "
            + "LEFT JOIN Users u ON rv.UserID = u.UserID "
            + "LEFT JOIN MonthlyPasses mp ON t.LicensePlate = mp.LicensePlate "
            + "LEFT JOIN Users u2 ON mp.UserID = u2.UserID ";

    private TransactionDTO mapTransaction(ResultSet rs) throws SQLException {
        TransactionDTO tx = new TransactionDTO();
        tx.setLicensePlate(rs.getString("LicensePlate"));
        tx.setTypeName(rs.getString("TypeName"));
        tx.setSlotCode(rs.getString("SlotCode"));
        tx.setCheckInTime(rs.getTimestamp("CheckInTime"));
        tx.setCheckOutTime(rs.getTimestamp("CheckOutTime"));
        tx.setStatus(rs.getString("Status"));
        tx.setCustomerName(rs.getString("CustomerName"));
        tx.setCustomerPhone(rs.getString("CustomerPhone"));
        return tx;
    }

    public int getTotalParkedVehicles() {
        if (connection == null) {
            return 0;
        }
        String sql = "SELECT COUNT(*) FROM Tickets WHERE Status = 'Active'";
        try (PreparedStatement st = connection.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0;
    }

    public double getTodayRevenue() {
        if (connection == null) {
            return 0;
        }
        String sql = "SELECT COALESCE(SUM(TotalFee), 0) FROM Tickets WHERE Status = 'Completed' AND CAST(CheckOutTime AS DATE) = CAST(GETDATE() AS DATE)";
        try (PreparedStatement st = connection.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            if (rs.next()) {
                return rs.getDouble(1);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0;
    }

    public List<TransactionDTO> getRecentTransactions() {
        List<TransactionDTO> list = new ArrayList<>();
        if (connection == null) {
            return list;
        }
        String sql = TRANSACTION_SELECT.replaceFirst("^SELECT ", "SELECT TOP 5 ")
                + "ORDER BY COALESCE(t.CheckOutTime, t.CheckInTime) DESC";
        try (PreparedStatement st = connection.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                list.add(mapTransaction(rs));
            }
        } catch (Exception e) {
            System.out.println("LỖI SQL TẠI getRecentTransactions:");
            e.printStackTrace();
        }
        return list;
    }

    public List<SlotDTO> getAvailableSlots() {
        List<SlotDTO> list = new ArrayList<>();
        if (connection == null) {
            return list;
        }
        String sql = "SELECT SlotID, SlotCode, TypeID, Zone FROM ParkingSlots WHERE Status = 'Available' ORDER BY SlotCode";
        try (PreparedStatement st = connection.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                SlotDTO s = new SlotDTO();
                s.setSlotId(rs.getInt("SlotID"));
                s.setSlotCode(rs.getString("SlotCode"));
                s.setTypeId(rs.getInt("TypeID"));
                s.setZone(rs.getString("Zone"));
                list.add(s);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    static String performCheckIn(Connection conn, String licensePlate, int typeId, int slotId, int staffId, boolean isMonthlyPass) {
        if (conn == null) {
            return "Lỗi kết nối CSDL!";
        }
        String plate = licensePlate != null ? licensePlate.trim().toUpperCase() : "";
        if (plate.isEmpty()) {
            return "Biển số xe không được để trống!";
        }
        try {
            conn.setAutoCommit(false);

            String sqlCheckReg = "SELECT TOP 1 rv.TypeID FROM RegisteredVehicles rv "
                    + "JOIN Users u ON rv.UserID = u.UserID "
                    + "WHERE rv.LicensePlate = ? AND rv.IsActive = 1 AND u.RoleID = 3 AND u.IsActive = 1";
            try (PreparedStatement stReg = conn.prepareStatement(sqlCheckReg)) {
                stReg.setString(1, plate);
                try (ResultSet rsReg = stReg.executeQuery()) {
                    if (!rsReg.next()) {
                        conn.rollback();
                        return "Xe chưa được đăng ký bởi tài khoản khách hàng nào trên hệ thống! Không thể vào bãi.";
                    }
                    if (rsReg.getInt("TypeID") != typeId) {
                        conn.rollback();
                        return "Loại xe không khớp với thông tin xe khách hàng đã đăng ký!";
                    }
                }
            }

            String sqlCheckActive = "SELECT 1 FROM Tickets WHERE LicensePlate = ? AND Status = 'Active'";
            try (PreparedStatement stCheck = conn.prepareStatement(sqlCheckActive)) {
                stCheck.setString(1, plate);
                try (ResultSet rs = stCheck.executeQuery()) {
                    if (rs.next()) {
                        conn.rollback();
                        return "Biển số xe này hiện đang đỗ trong bãi!";
                    }
                }
            }

            String expectedSlotStatus = isMonthlyPass ? "Reserved" : "Available";
            String sqlUpdateSlot = "UPDATE ParkingSlots SET Status = 'Occupied' WHERE SlotID = ? AND Status = ? AND TypeID = ?";
            try (PreparedStatement stSlot = conn.prepareStatement(sqlUpdateSlot)) {
                stSlot.setInt(1, slotId);
                stSlot.setString(2, expectedSlotStatus);
                stSlot.setInt(3, typeId);
                if (stSlot.executeUpdate() == 0) {
                    conn.rollback();
                    return isMonthlyPass
                            ? "Ô đỗ vé tháng không ở trạng thái sẵn sàng!"
                            : "Ô đỗ không còn trống hoặc không khớp loại xe!";
                }
            }

            String sqlInsertTicket = "INSERT INTO Tickets (LicensePlate, SlotID, TypeID, IsMonthlyPass, StaffInID, Status, CheckInTime) VALUES (?, ?, ?, ?, ?, 'Active', GETDATE())";
            try (PreparedStatement stTicket = conn.prepareStatement(sqlInsertTicket)) {
                stTicket.setString(1, plate);
                stTicket.setInt(2, slotId);
                stTicket.setInt(3, typeId);
                stTicket.setBoolean(4, isMonthlyPass);
                stTicket.setInt(5, staffId);
                stTicket.executeUpdate();
            }

            conn.commit();
            return "SUCCESS";
        } catch (Exception e) {
            try {
                conn.rollback();
            } catch (Exception ex) {
            }
            e.printStackTrace();
            return "Lỗi CSDL khi ghi nhận xe vào bãi!";
        } finally {
            try {
                conn.setAutoCommit(true);
            } catch (Exception ex) {
            }
        }
    }

    static double performCheckOut(Connection conn, String whereSql, Object key, int staffOutId) {
        if (conn == null) {
            return -1;
        }
        String sqlSelect = "SELECT TOP 1 t.TicketID, t.SlotID, t.CheckInTime, t.IsMonthlyPass, v.PricePerHour "
                + "FROM Tickets t JOIN VehicleTypes v ON t.TypeID = v.TypeID "
                + "WHERE " + whereSql + " AND t.Status = 'Active'";
        String sqlUpdateTicket = "UPDATE Tickets SET CheckOutTime = GETDATE(), TotalFee = ?, StaffOutID = ?, Status = 'Completed' WHERE TicketID = ? AND Status = 'Active'";
        String sqlCheckMonthlySlot = "SELECT 1 FROM MonthlyPasses WHERE SlotID = ? AND IsActive = 1 AND EndDate >= CAST(GETDATE() AS DATE)";
        String sqlUpdateSlot = "UPDATE ParkingSlots SET Status = ? WHERE SlotID = ?";

        try {
            conn.setAutoCommit(false);

            int ticketId;
            int slotId;
            java.sql.Timestamp checkInTime;
            boolean isMonthlyPass;
            double pricePerHour;

            try (PreparedStatement psSelect = conn.prepareStatement(sqlSelect)) {
                psSelect.setObject(1, key);
                try (ResultSet rs = psSelect.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return -1;
                    }
                    ticketId = rs.getInt("TicketID");
                    slotId = rs.getInt("SlotID");
                    checkInTime = rs.getTimestamp("CheckInTime");
                    isMonthlyPass = rs.getBoolean("IsMonthlyPass");
                    pricePerHour = rs.getDouble("PricePerHour");
                }
            }

            double fee = 0;
            if (!isMonthlyPass) {
                long diffMs = checkInTime != null ? Math.max(0L, System.currentTimeMillis() - checkInTime.getTime()) : 0L;
                long diffHours = Math.max(1L, (long) Math.ceil(diffMs / 3600000.0));
                fee = diffHours * pricePerHour;
            }

            try (PreparedStatement psUpdateTicket = conn.prepareStatement(sqlUpdateTicket)) {
                psUpdateTicket.setDouble(1, fee);
                psUpdateTicket.setInt(2, staffOutId);
                psUpdateTicket.setInt(3, ticketId);
                if (psUpdateTicket.executeUpdate() == 0) {
                    conn.rollback();
                    return -1;
                }
            }

            // Giữ trạng thái Reserved nếu ô đỗ thuộc vé tháng đang hoạt động
            String nextSlotStatus = "Available";
            if (isMonthlyPass) {
                try (PreparedStatement psMonthly = conn.prepareStatement(sqlCheckMonthlySlot)) {
                    psMonthly.setInt(1, slotId);
                    try (ResultSet rsMonthly = psMonthly.executeQuery()) {
                        if (rsMonthly.next()) {
                            nextSlotStatus = "Reserved";
                        }
                    }
                }
            }

            try (PreparedStatement psUpdateSlot = conn.prepareStatement(sqlUpdateSlot)) {
                psUpdateSlot.setString(1, nextSlotStatus);
                psUpdateSlot.setInt(2, slotId);
                psUpdateSlot.executeUpdate();
            }

            conn.commit();
            return fee;
        } catch (Exception e) {
            try {
                conn.rollback();
            } catch (Exception ex) {
            }
            e.printStackTrace();
            return -1;
        } finally {
            try {
                conn.setAutoCommit(true);
            } catch (Exception ex) {
            }
        }
    }

    public String checkInVehicle(String licensePlate, int typeId, int slotId, int staffId) {
        return performCheckIn(connection, licensePlate, typeId, slotId, staffId, false);
    }

    public double checkOutVehicle(String licensePlate, int staffOutId) {
        String plate = licensePlate != null ? licensePlate.trim().toUpperCase() : "";
        if (plate.isEmpty()) {
            return -1;
        }
        return performCheckOut(connection, "t.LicensePlate = ?", plate, staffOutId);
    }

    private String buildWhereClause(String lp, String type, String zone, String st, String fDate, String tDate, List<Object> params) {
        StringBuilder sql = new StringBuilder(" WHERE 1=1 ");
        if (lp != null && !lp.trim().isEmpty()) {
            sql.append(" AND t.LicensePlate LIKE ? ");
            params.add("%" + lp.trim() + "%");
        }
        if (type != null && !type.trim().isEmpty()) {
            try {
                params.add(Integer.valueOf(type.trim()));
                sql.append(" AND t.TypeID = ? ");
            } catch (NumberFormatException e) {
                sql.append(" AND 1=0 ");
            }
        }
        if (zone != null && !zone.trim().isEmpty()) {
            sql.append(" AND ps.Zone = ? ");
            params.add(zone.trim());
        }
        if (st != null && !st.trim().isEmpty()) {
            sql.append(" AND t.Status = ? ");
            params.add(st.trim());
        }
        if (fDate != null && !fDate.trim().isEmpty()) {
            try {
                params.add(java.sql.Date.valueOf(fDate.trim()));
                sql.append(" AND CAST(COALESCE(t.CheckOutTime, t.CheckInTime) AS DATE) >= ? ");
            } catch (IllegalArgumentException e) {
                sql.append(" AND 1=0 ");
            }
        }
        if (tDate != null && !tDate.trim().isEmpty()) {
            try {
                params.add(java.sql.Date.valueOf(tDate.trim()));
                sql.append(" AND CAST(COALESCE(t.CheckOutTime, t.CheckInTime) AS DATE) <= ? ");
            } catch (IllegalArgumentException e) {
                sql.append(" AND 1=0 ");
            }
        }
        return sql.toString();
    }

    public int getTotalTransactionsCount(String lp, String type, String zone, String st, String fDate, String tDate) {
        if (connection == null) {
            return 0;
        }
        List<Object> params = new ArrayList<>();
        String sql = "SELECT COUNT(*) FROM Tickets t JOIN ParkingSlots ps ON t.SlotID = ps.SlotID "
                + buildWhereClause(lp, type, zone, st, fDate, tDate, params);
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                pst.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0;
    }

    public List<TransactionDTO> getTransactionsByPage(int page, int pageSize, String lp, String type, String zone, String st, String fDate, String tDate) {
        List<TransactionDTO> list = new ArrayList<>();
        if (connection == null) {
            return list;
        }
        List<Object> params = new ArrayList<>();
        int offset = Math.max(0, (page - 1) * pageSize);

        String sql = TRANSACTION_SELECT
                + buildWhereClause(lp, type, zone, st, fDate, tDate, params)
                + "ORDER BY COALESCE(t.CheckOutTime, t.CheckInTime) DESC "
                + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
        try (PreparedStatement pst = connection.prepareStatement(sql)) {
            int idx = 1;
            for (Object p : params) {
                pst.setObject(idx++, p);
            }
            pst.setInt(idx++, offset);
            pst.setInt(idx, pageSize);

            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    list.add(mapTransaction(rs));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<TransactionDTO> getTransactionsByUserId(int userId) {
        return getTransactionsByUserId(userId, null, null);
    }

    public List<TransactionDTO> getTransactionsByUserId(int userId, String licensePlate, String status) {
        List<TransactionDTO> list = new ArrayList<>();
        if (connection == null) {
            return list;
        }
        StringBuilder sql = new StringBuilder(
                TRANSACTION_SELECT.replaceFirst("^SELECT ", "SELECT TOP 20 ")
                + "WHERE t.LicensePlate IN (SELECT LicensePlate FROM RegisteredVehicles WHERE UserID = ? UNION SELECT LicensePlate FROM MonthlyPasses WHERE UserID = ?) ");
        List<Object> params = new ArrayList<>();
        params.add(userId);
        params.add(userId);
        if (licensePlate != null && !licensePlate.trim().isEmpty()) {
            sql.append(" AND t.LicensePlate LIKE ? ");
            params.add("%" + licensePlate.trim() + "%");
        }
        if (status != null && !status.trim().isEmpty()) {
            sql.append(" AND t.Status = ? ");
            params.add(status.trim());
        }
        sql.append(" ORDER BY COALESCE(t.CheckOutTime, t.CheckInTime) DESC");

        try (PreparedStatement st = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                st.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    list.add(mapTransaction(rs));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }
}
