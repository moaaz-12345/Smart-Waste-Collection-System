package com.smartwaste;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;
import java.util.Map;

/** Process 1.0 Manage Pickup Requests. */
@WebServlet("/api/requests")
public class RequestServlet extends HttpServlet {

    /** Students/staff see their own requests; the administrator sees all requests with the assigned worker. */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User u = Util.user(req);
        try (Connection c = DB.get()) {
            List<Map<String, Object>> rows;
            if (u.role.equals("Administrator")) {
                rows = Util.query(c, "SELECT r.*, w.FullName AS WorkerName FROM PICKUP_REQUESTS r "
                        + "LEFT JOIN PICKUP_SCHEDULES s ON s.RequestID=r.RequestID "
                        + "LEFT JOIN USERS w ON w.UserID=s.WorkerID ORDER BY r.RequestID");
            } else if (u.role.equals("Student") || u.role.equals("Staff")) {
                rows = Util.query(c, "SELECT * FROM PICKUP_REQUESTS WHERE UserID=? ORDER BY RequestID DESC", u.id);
            } else {
                Util.error(resp, 403, "You do not have permission for this action.");
                return;
            }
            Util.json(resp, 200, rows);
        } catch (Exception e) {
            Util.error(resp, 500, "Database error: " + e.getMessage());
        }
    }

    /** Saves a new pickup request after checking that all required fields are filled. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!Util.role(req, resp, "Student", "Staff")) return;
        User u = Util.user(req);
        String loc = req.getParameter("loc"), mat = req.getParameter("mat");
        String qty = req.getParameter("qty"), time = req.getParameter("time");
        if (isBlank(loc) || isBlank(mat) || isBlank(qty) || isBlank(time)) {
            Util.error(resp, 400, "Please fill in all required fields.");
            return;
        }
        BigDecimal q;
        try {
            q = new BigDecimal(qty.trim());
        } catch (NumberFormatException e) {
            Util.error(resp, 400, "Quantity must be a number.");
            return;
        }
        if (q.signum() <= 0) {
            Util.error(resp, 400, "Quantity must be greater than zero.");
            return;
        }
        try (Connection c = DB.get()) {
            long id = Util.insert(c, "INSERT INTO PICKUP_REQUESTS (UserID,CampusLocation,MaterialType,EstimatedQuantity,PreferredPickupTime,SubmittedAt,RequestStatus) "
                    + "VALUES (?,?,?,?,?,NOW(),'Submitted')", u.id, loc.trim(), mat.trim(), q, time.trim().replace('T', ' '));
            Map<String, Object> m = Util.ok();
            m.put("id", id);
            Util.json(resp, 200, m);
        } catch (Exception e) {
            Util.error(resp, 500, "Database error: " + e.getMessage());
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
