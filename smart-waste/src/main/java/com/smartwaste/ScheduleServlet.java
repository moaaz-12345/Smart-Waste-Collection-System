package com.smartwaste;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;

/** Process 2.0 Schedule and Assign Pickups (administrator only). */
@WebServlet(urlPatterns = {"/api/schedule", "/api/workers"})
public class ScheduleServlet extends HttpServlet {

    /** List of collection workers for the "Assigned Worker" drop-down. */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!Util.role(req, resp, "Administrator")) return;
        try (Connection c = DB.get()) {
            Util.json(resp, 200, Util.query(c, "SELECT UserID, FullName FROM USERS WHERE CampusRole='Worker' ORDER BY FullName"));
        } catch (Exception e) {
            Util.error(resp, 500, "Database error: " + e.getMessage());
        }
    }

    /** Creates the schedule, assigns the worker, and sets the request status to Scheduled. */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!Util.role(req, resp, "Administrator")) return;
        String rid = req.getParameter("rid"), worker = req.getParameter("worker"), when = req.getParameter("when");
        if (rid == null || worker == null || when == null || worker.isEmpty() || when.isEmpty()) {
            Util.error(resp, 400, "Please choose a worker and a pickup date and time.");
            return;
        }
        try (Connection c = DB.get()) {
            c.setAutoCommit(false);
            try {
                long open = Util.num(c, "SELECT COUNT(*) FROM PICKUP_REQUESTS WHERE RequestID=? AND RequestStatus='Submitted'", Integer.parseInt(rid));
                if (open == 0) {
                    c.rollback();
                    Util.error(resp, 400, "This request is already scheduled.");
                    return;
                }
                Util.insert(c, "INSERT INTO PICKUP_SCHEDULES (RequestID,WorkerID,PlannedPickupDateTime,ScheduleStatus) VALUES (?,?,?,'Scheduled')",
                        Integer.parseInt(rid), Integer.parseInt(worker), Util.ts(when));
                Util.update(c, "UPDATE PICKUP_REQUESTS SET RequestStatus='Scheduled' WHERE RequestID=?", Integer.parseInt(rid));
                c.commit();
                Util.json(resp, 200, Util.ok());
            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        } catch (Exception e) {
            Util.error(resp, 500, "Database error: " + e.getMessage());
        }
    }
}
