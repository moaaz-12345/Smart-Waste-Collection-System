package com.smartwaste;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Access control: every /api/* call needs a signed-in user, except login, logout, me and register. */
@WebFilter("/api/*")
public class AuthFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        req.setCharacterEncoding("UTF-8");
        String path = req.getServletPath();
        boolean open = path.equals("/api/login") || path.equals("/api/logout") || path.equals("/api/me") || path.equals("/api/register");
        if (!open && Util.user(req) == null) {
            Util.error(resp, 401, "Please sign in first.");
            return;
        }
        chain.doFilter(request, response);
    }
}
