package com.smartwaste;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.util.Map;

/**
 * Account creation.
 * /api/register : open page, anyone can create a Student or Staff account and is signed in at once.
 * /api/users    : administrator only, lists users and creates any role (this is how Worker accounts are added).
 */
@WebServlet(urlPatterns = {"/api/register", "/api/users"})
public class RegisterServlet extends HttpServlet {

    private static final java.util.regex.Pattern EMAIL = java.util.regex.Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!req.getServletPath().equals("/api/users")) { Util.error(resp, 405, "Use POST."); return; }
        if (!Util.role(req, resp, "Administrator")) return;
        try (Connection c = DB.get()) {
            Util.json(resp, 200, Util.query(c, "SELECT UserID, FullName, Email, CampusRole FROM USERS ORDER BY UserID DESC"));
        } catch (Exception e) {
            Util.error(resp, 500, "Database error: " + e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        boolean admin = req.getServletPath().equals("/api/users");
        if (admin && !Util.role(req, resp, "Administrator")) return;

        String name = trim(req.getParameter("name")), email = trim(req.getParameter("email")).toLowerCase();
        String password = req.getParameter("password") == null ? "" : req.getParameter("password");
        String role = trim(req.getParameter("role"));

        if (name.length() < 3) { Util.error(resp, 400, "Please enter your full name (at least 3 letters)."); return; }
        if (!EMAIL.matcher(email).matches()) { Util.error(resp, 400, "Please enter a valid email address."); return; }
        if (password.length() < 6) { Util.error(resp, 400, "Password must be at least 6 characters."); return; }
        if (admin) {
            if (!java.util.Arrays.asList("Student", "Staff", "Worker", "Administrator").contains(role)) { Util.error(resp, 400, "Choose a role."); return; }
        } else if (!role.equals("Student") && !role.equals("Staff")) {
            role = "Student"; // public sign-up can never create a Worker or an Administrator
        }
        if (!admin && !password.equals(req.getParameter("confirm"))) { Util.error(resp, 400, "Passwords do not match."); return; }

        try (Connection c = DB.get()) {
            if (Util.one(c, "SELECT UserID FROM USERS WHERE Email=?", email) != null) {
                Util.error(resp, 409, "This email is already registered.");
                return;
            }
            long id = Util.insert(c, "INSERT INTO USERS (FullName,Email,CampusRole,PasswordHash) VALUES (?,?,?,?)", name, email, role, Util.hash(password));
            Map<String, Object> m = Util.ok();
            if (!admin) { // public sign-up: sign the new user in
                req.getSession().setAttribute("user", new User((int) id, name, role));
                Map<String, Object> user = new java.util.LinkedHashMap<>();
                user.put("id", (int) id); user.put("name", name); user.put("role", role);
                m.put("user", user);
            }
            Util.json(resp, 200, m);
        } catch (Exception e) {
            Util.error(resp, 500, "Database error: " + e.getMessage());
        }
    }

    private static String trim(String s) { return s == null ? "" : s.trim(); }
}
