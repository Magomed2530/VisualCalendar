// Обрабатывает выход из аккаунта. Завершает сессию при POST и перенаправляет на страницу входа.

package org.example.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {

    private static final Logger LOGGER = LoggerFactory.getLogger(LogoutServlet.class);

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) {
        // Получаем текущую сессию, если она ещё есть.
        HttpSession session = request.getSession(false);

        if (session != null) {
            // Удаляем состояние входа вместе с сессией.
            session.invalidate();
            LOGGER.info("Сессия завершена");
        }

        // После выхода браузер открывает форму входа через GET.
        response.setStatus(HttpServletResponse.SC_SEE_OTHER);
        response.setHeader("Location", request.getContextPath() + "/login");
    }
}