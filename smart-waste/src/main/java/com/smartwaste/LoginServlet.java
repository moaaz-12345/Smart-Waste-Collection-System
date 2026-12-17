package com.smartwaste;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

/** Sign in, sign out, and "who am I". */
@WebServlet(urlPatterns = {"/api/login", "/api/logout", "/api/me"})
public class LoginServlet extends HttpServlet {

    private static Map<String, Object> userJson(User u) {
        Map<String, Object> m = Util.ok();
        Map<String, Object> user = new LinkedHashMap<>();
        user.put("id", u.id);
        user.put("name", u.name);
        user.put("role", u.role);
        m.put("user", user);
        return m;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User u = Util.user(req);
        if (u == null) {
            Map<String, Object> m = Util.ok();
            m.put("user", null);
            Util.json(resp, 200, m);
        } else {
            Util.json(resp, 200, userJson(u));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (req.getServletPath().equals("/api/logout")) {
            req.getSession().invalidate();
            Util.json(resp, 200, Util.ok());
            return;
        }
        String email = req.getParameter("email");
        String password = req.getParameter("password");
        if (email == null || password == null) {
            Util.error(resp, 400, "Email and password are required.");
            return;
        }
        try (Connection c = DB.get()) {
            Map<String, Object> row = Util.one(c, "SELECT * FROM USERS WHERE Email=?", email.trim());
            if (row == null || !Util.verify(password, (String) row.get("PasswordHash"))) {
                Util.error(resp, 401, "Wrong email or password.");
                return;
            }
            User u = new User(((Number) row.get("UserID")).intValue(), (String) row.get("FullName"), (String) row.get("CampusRole"));
            req.getSession().setAttribute("user", u);
            Util.json(resp, 200, userJson(u));
        } catch (Exception e) {
            Util.error(resp, 500, "Database error: " + e.getMessage());
        }
    }
}
