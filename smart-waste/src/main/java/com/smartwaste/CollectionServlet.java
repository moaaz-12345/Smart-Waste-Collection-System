package com.smartwaste;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.Map;

/** Process 3.0 Record and Verify Collection (worker only). Process 4.0 awards the points here, once. */
@WebServlet("/api/collection")
public class CollectionServlet extends HttpServlet {

    /** Pickups assigned to the signed-in worker that are not collected yet. */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!Util.role(req, resp, "Worker")) return;
        User u = Util.user(req);
        try (Connection c = DB.get()) {
            Util.json(resp, 200, Util.query(c, "SELECT r.*, s.PlannedPickupDateTime FROM PICKUP_SCHEDULES s "
                    + "JOIN PICKUP_REQUESTS r ON r.RequestID=s.RequestID "
                    + "WHERE s.WorkerID=? AND s.ScheduleStatus='Scheduled' ORDER BY s.PlannedPickupDateTime", u.id));
        } catch (Exception e) {
            Util.error(resp, 500, "Database error: " + e.getMessage());
        }
    }

    /** Saves the verified weight, completes the request, and awards points once (10 points per kg). */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!Util.role(req, resp, "Worker")) return;
        User u = Util.user(req);
        String rid = req.getParameter("rid"), mat = req.getParameter("mat"), weight = req.getParameter("weight");
        BigDecimal w;
        try {
            w = new BigDecimal(weight.trim());
        } catch (Exception e) {
            Util.error(resp, 400, "Please enter the accepted weight.");
            return;
        }
        if (w.signum() <= 0 || mat == null || mat.trim().isEmpty()) {
            Util.error(resp, 400, "Please enter the material type and a weight greater than zero.");
            return;
        }
        try (Connection c = DB.get()) {
            c.setAutoCommit(false);
            try {
                int requestId = Integer.parseInt(rid);
                // the pickup must be assigned to this worker and not collected yet
                Map<String, Object> sch = Util.one(c, "SELECT s.ScheduleID, r.UserID FROM PICKUP_SCHEDULES s JOIN PICKUP_REQUESTS r ON r.RequestID=s.RequestID "
                        + "WHERE s.RequestID=? AND s.WorkerID=? AND s.ScheduleStatus='Scheduled'", requestId, u.id);
                if (sch == null) {
                    c.rollback();
                    Util.error(resp, 400, "This pickup is not assigned to you or is already collected.");
                    return;
                }
                long collectionId = Util.insert(c, "INSERT INTO COLLECTION_RECORDS (RequestID,WorkerID,CompletedAt,ActualMaterialType,ActualAcceptedWeight,VerificationStatus) "
                        + "VALUES (?,?,NOW(),?,?,'Verified')", requestId, u.id, mat.trim(), w);
                int points = w.multiply(BigDecimal.TEN).intValue();
                Util.insert(c, "INSERT INTO POINTS_TRANSACTIONS (UserID,CollectionID,RewardID,TransactionType,PointsAmount,TransactionDate,TransactionStatus) "
                        + "VALUES (?,?,NULL,'Earned',?,NOW(),'Completed')", ((Number) sch.get("UserID")).intValue(), collectionId, points);
                Util.update(c, "UPDATE PICKUP_REQUESTS SET RequestStatus='Completed' WHERE RequestID=?", requestId);
                Util.update(c, "UPDATE PICKUP_SCHEDULES SET ScheduleStatus='Completed' WHERE RequestID=?", requestId);
                c.commit();
                Map<String, Object> m = Util.ok();
                m.put("points", points);
                Util.json(resp, 200, m);
            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        } catch (Exception e) {
            Util.error(resp, 500, "Database error: " + e.getMessage());
        }
    }
}
