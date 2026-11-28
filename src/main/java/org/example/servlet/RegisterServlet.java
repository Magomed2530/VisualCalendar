// Обрабатывает регистрацию. Показывает форму, передаёт данные сервису и выводит сообщение о результате.

package org.example.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.example.listener.ApplicationContextListener;
import org.example.repository.UserRepository;
import org.example.service.AuthService;
import org.example.service.AuthService.RegistrationResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

@WebServlet("/register")
public class RegisterServlet extends HttpServlet {

    private static final Logger LOGGER = LoggerFactory.getLogger(RegisterServlet.class);
    private static final String SUCCESS_ATTRIBUTE = "registrationSucceeded";

    private AuthService authService;

    @Override
    public void init() throws ServletException {
        Object attribute = getServletContext().getAttribute(
                ApplicationContextListener.USER_REPOSITORY_ATTRIBUTE);

        if (!(attribute instanceof UserRepository userRepository)) {
            throw new ServletException("Репозиторий пользователей не настроен");
        }
        /* тоже самое что
        if (!(attribute instanceof UserRepository)) {
            throw new ServletException("Репозиторий пользователей не настроен");
        }
        UserRepository userRepository = (UserRepository) attribute;
         */
        authService = new AuthService(userRepository);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Проверяем, осталось ли сообщение о регистрации после перенаправления.
        HttpSession session = request.getSession(false);
        if (session != null) {
            synchronized (session) {
                // в SUCCESS_ATTRIBUTE - registrationSucceeded ставится Boolean.TRUE в doPost
                request.setAttribute("registered", Boolean.TRUE.equals(session.getAttribute(SUCCESS_ATTRIBUTE)));
                // Сообщение об успехе берётся из сессии один раз.
                session.removeAttribute(SUCCESS_ATTRIBUTE);
            }
        }
        request.getRequestDispatcher("/WEB-INF/jsp/auth/register.jsp").forward(request, response);    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // задаёт UTF‑8 до чтения параметров, чтобы имя с русскими буквами правильно прочиталось из тела запроса
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());

        String email = request.getParameter("email");
        String username = request.getParameter("username");
        RegistrationResult result;
        try {
            // Просим сервис проверить поля, вычислить хеш пароля и добавить аккаунт.
            result = authService.register(email, username, request.getParameter("password"));
        } catch (SQLException exception) {
            LOGGER.error("Не удалось сохранить пользователя", exception);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Регистрация временно недоступна.");
            return;
        }

        // Сохраняем одноразовое сообщение об успехе и выполняем перенаправление.
        if (result == RegistrationResult.CREATED) {
            request.getSession().setAttribute(SUCCESS_ATTRIBUTE, Boolean.TRUE);
            LOGGER.info("Пользователь зарегистрирован");
            response.setStatus(HttpServletResponse.SC_SEE_OTHER);
            response.setHeader("Location", request.getContextPath() + "/register");
        } else {
            // При ошибке оставляем введённые почту и имя на странице регистрации.
            response.setStatus(result == RegistrationResult.EMAIL_TAKEN
                    ? HttpServletResponse.SC_CONFLICT : HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("error", result.message());
            request.setAttribute("email", email);
            request.setAttribute("username", username);
            request.getRequestDispatcher("/WEB-INF/jsp/auth/register.jsp").forward(request, response);

        }
    }
}