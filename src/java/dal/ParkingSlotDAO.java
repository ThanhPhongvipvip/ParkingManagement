/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dal;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import model.ParkingSlot;

/**
 *
 * @author ZunzZunn
 */
public class ParkingSlotDAO extends DBContext {

    private static String escapeJson(String val) {
        if (val == null) {
            return "";
        }
        return val.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "")
                .replace("\n", "\\n");
    }

    public int getAvailableSpots() {
        if (connection == null) {
            return 0;
        }
        String sql = "SELECT COUNT(*) FROM ParkingSlots WHERE Status = 'Available'";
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

    public List<ParkingSlot> getSlotsByType(int typeId) {
        List<ParkingSlot> list = new ArrayList<>();
        if (connection == null) {
            return list;
        }
        String sql = "SELECT * FROM ParkingSlots WHERE TypeID = ? ORDER BY SlotCode";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setInt(1, typeId);
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    ParkingSlot slot = new ParkingSlot();
                    slot.setSlotID(rs.getInt("SlotID"));
                    slot.setSlotCode(rs.getString("SlotCode"));
                    slot.setZone(rs.getString("Zone"));
                    slot.setTypeID(rs.getInt("TypeID"));
                    slot.setStatus(rs.getString("Status"));
                    list.add(slot);
                }
            }
        } catch (SQLException e) {
            System.out.println(e);
        }
        return list;
    }

    public String getSlotDetailJson(int slotId) {
        if (connection == null) {
            return "{}";
        }
        String json = "{}";
        String sql = "SELECT s.SlotID, s.SlotCode, s.Status, s.TypeID, "
                + "t.TicketID, t.LicensePlate, FORMAT(t.CheckInTime, 'HH:mm - dd/MM/yyyy') AS CheckInTime, t.IsMonthlyPass, "
                + "COALESCE(uOwner.FullName, mp.FullName) AS OwnerName, "
                + "COALESCE(uOwner.PhoneNumber, mp.PhoneNumber) AS OwnerPhone, "
                + "mp.LicensePlate AS PassPlate, mp.EndDate AS PassEndDate, mp.IsActive AS PassActive, mp.FullName AS CustomerName, mp.PhoneNumber "
                + "FROM ParkingSlots s "
                + "LEFT JOIN Tickets t ON s.SlotID = t.SlotID AND t.Status = 'Active' "
                + "LEFT JOIN RegisteredVehicles rv ON t.LicensePlate = rv.LicensePlate "
                + "LEFT JOIN Users uOwner ON rv.UserID = uOwner.UserID "
                + "OUTER APPLY (SELECT TOP 1 m.LicensePlate, m.EndDate, m.IsActive, u.FullName, u.PhoneNumber "
                + "             FROM MonthlyPasses m LEFT JOIN Users u ON m.UserID = u.UserID "
                + "             WHERE m.SlotID = s.SlotID ORDER BY m.IsActive DESC, m.EndDate DESC) mp "
                + "WHERE s.SlotID = ?";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setInt(1, slotId);
            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) {
                    java.sql.Date passEnd = rs.getDate("PassEndDate");
                    boolean passActive = rs.getBoolean("PassActive");
                    boolean passExpired = passEnd != null && (!passActive || passEnd.toLocalDate().isBefore(LocalDate.now()));
                    String endDateStr = passEnd != null ? new SimpleDateFormat("dd/MM/yyyy").format(passEnd) : "";

                    json = "{"
                            + "\"slotId\":" + rs.getInt("SlotID") + ","
                            + "\"slotCode\":\"" + escapeJson(rs.getString("SlotCode")) + "\","
                            + "\"status\":\"" + escapeJson(rs.getString("Status")) + "\","
                            + "\"typeId\":" + rs.getInt("TypeID") + ","
                            + "\"licensePlate\":\"" + escapeJson(rs.getString("LicensePlate")) + "\","
                            + "\"checkInTime\":\"" + escapeJson(rs.getString("CheckInTime")) + "\","
                            + "\"isMonthlyPass\":" + rs.getBoolean("IsMonthlyPass") + ","
                            + "\"ownerName\":\"" + escapeJson(rs.getString("OwnerName")) + "\","
                            + "\"ownerPhone\":\"" + escapeJson(rs.getString("OwnerPhone")) + "\","
                            + "\"passLicensePlate\":\"" + escapeJson(rs.getString("PassPlate")) + "\","
                            + "\"customerName\":\"" + escapeJson(rs.getString("CustomerName")) + "\","
                            + "\"phoneNumber\":\"" + escapeJson(rs.getString("PhoneNumber")) + "\","
                            + "\"passEndDate\":\"" + escapeJson(endDateStr) + "\","
                            + "\"passExpired\":" + passExpired
                            + "}";
                }
            }
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        return json;
    }

    public String quickCheckIn(int slotId, String licensePlate, int typeId, int staffId) {
        return TicketDAO.performCheckIn(connection, licensePlate, typeId, slotId, staffId, false);
    }

    public String quickCheckInMonthly(int slotId, int staffId) {
        if (connection == null) {
            return "Lỗi kết nối CSDL!";
        }
        String sql = "SELECT TOP 1 LicensePlate, TypeID, EndDate, IsActive FROM MonthlyPasses WHERE SlotID = ? ORDER BY IsActive DESC, EndDate DESC";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setInt(1, slotId);
            try (ResultSet rs = st.executeQuery()) {
                if (!rs.next()) {
                    return "Không tìm thấy vé tháng gắn với ô đỗ này!";
                }
                boolean isActive = rs.getBoolean("IsActive");
                java.sql.Date endDate = rs.getDate("EndDate");
                if (!isActive || endDate == null || endDate.toLocalDate().isBefore(LocalDate.now())) {
                    return "Vé tháng đã hết hạn! Từ chối cho xe vào bãi theo vé tháng.";
                }
                return TicketDAO.performCheckIn(connection, rs.getString("LicensePlate"), rs.getInt("TypeID"), slotId, staffId, true);
            }
        } catch (SQLException e) {
            return "Lỗi CSDL: " + e.getMessage();
        }
    }

    public double quickCheckOut(int slotId, int staffId) {
        return TicketDAO.performCheckOut(connection, "t.SlotID = ?", slotId, staffId);
    }

    public boolean updateSlotStatus(int slotId, String status) {
        if (connection == null) {
            return false;
        }
        if (!"Available".equals(status) && !"Maintenance".equals(status)) {
            return false;
        }
        String sql = "UPDATE ParkingSlots SET Status = ? WHERE SlotID = ? AND Status IN ('Available', 'Maintenance')";
        try (PreparedStatement st = connection.prepareStatement(sql)) {
            st.setString(1, status);
            st.setInt(2, slotId);
            return st.executeUpdate() > 0;
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        return false;
    }
}
