package org.example.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.example.servlet.LoginServlet;

import java.io.IOException;

@WebFilter("/calendar/*")
public class AuthenticationFilter extends HttpFilter {

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpSession session = request.getSession(false);

        if (session == null || !(session.getAttribute(LoginServlet.USER_ID_ATTRIBUTE) instanceof Long userId)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        request.setAttribute(LoginServlet.USER_ID_ATTRIBUTE, userId);
        chain.doFilter(request, response);
    }
}