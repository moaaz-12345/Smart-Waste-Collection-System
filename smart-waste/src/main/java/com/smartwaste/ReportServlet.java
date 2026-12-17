package com.smartwaste;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

/** Process 5.0 Generate Reports (administrator only). */
@WebServlet("/api/reports")
public class ReportServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!Util.role(req, resp, "Administrator")) return;
        try (Connection c = DB.get()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("requests", Util.num(c, "SELECT COUNT(*) FROM PICKUP_REQUESTS"));
            m.put("completed", Util.num(c, "SELECT COUNT(*) FROM PICKUP_REQUESTS WHERE RequestStatus='Completed'"));
            m.put("weight", Util.one(c, "SELECT COALESCE(SUM(ActualAcceptedWeight),0) AS W FROM COLLECTION_RECORDS").get("W"));
            m.put("points", Util.num(c, "SELECT COALESCE(SUM(PointsAmount),0) FROM POINTS_TRANSACTIONS WHERE TransactionType='Earned'"));
            m.put("byStatus", Util.query(c, "SELECT RequestStatus AS Status, COUNT(*) AS Total FROM PICKUP_REQUESTS GROUP BY RequestStatus"));
            m.put("byMaterial", Util.query(c, "SELECT ActualMaterialType AS Material, SUM(ActualAcceptedWeight) AS Weight FROM COLLECTION_RECORDS GROUP BY ActualMaterialType"));
            Util.json(resp, 200, m);
        } catch (Exception e) {
            Util.error(resp, 500, "Database error: " + e.getMessage());
        }
    }
}
