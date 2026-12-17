package com.smartwaste;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

/** Process 4.0 Manage Points and Rewards (students and staff). */
@WebServlet("/api/points")
public class PointsServlet extends HttpServlet {

    /** Balance, available rewards, and points history. */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!Util.role(req, resp, "Student", "Staff")) return;
        User u = Util.user(req);
        try (Connection c = DB.get()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("balance", Util.balance(c, u.id));
            m.put("rewards", Util.query(c, "SELECT * FROM REWARDS WHERE AvailabilityStatus='Available' ORDER BY PointsRequired"));
            m.put("history", Util.query(c, "SELECT TransactionDate, TransactionType, PointsAmount FROM POINTS_TRANSACTIONS WHERE UserID=? ORDER BY TransactionID DESC", u.id));
            Util.json(resp, 200, m);
        } catch (Exception e) {
            Util.error(resp, 500, "Database error: " + e.getMessage());
        }
    }

    /** Redeems a reward if the user has enough points. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!Util.role(req, resp, "Student", "Staff")) return;
        User u = Util.user(req);
        try (Connection c = DB.get()) {
            c.setAutoCommit(false);
            try {
                int rewardId = Integer.parseInt(req.getParameter("reward"));
                Map<String, Object> r = Util.one(c, "SELECT * FROM REWARDS WHERE RewardID=? AND AvailabilityStatus='Available'", rewardId);
                int need = r == null ? 0 : ((Number) r.get("PointsRequired")).intValue();
                if (r == null || Util.balance(c, u.id) < need) {
                    c.rollback();
                    Util.error(resp, 400, "Not enough points.");
                    return;
                }
                Util.insert(c, "INSERT INTO POINTS_TRANSACTIONS (UserID,CollectionID,RewardID,TransactionType,PointsAmount,TransactionDate,TransactionStatus) "
                        + "VALUES (?,NULL,?,'Redeemed',?,NOW(),'Completed')", u.id, rewardId, need);
                c.commit();
                Map<String, Object> m = Util.ok();
                m.put("reward", r.get("RewardName"));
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
