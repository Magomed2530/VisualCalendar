// Обрабатывает вход в аккаунт. При успешной проверке создаёт или обновляет сессию и сохраняет в ней ID пользователя.

package org.example.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.example.listener.ApplicationContextListener;
import org.example.model.User;
import org.example.repository.UserRepository;
import org.example.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Optional;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    public static final String USER_ID_ATTRIBUTE = "userId";

    private static final Logger LOGGER = LoggerFactory.getLogger(LoginServlet.class);
    private static final String LOGIN_JSP = "/WEB-INF/jsp/auth/login.jsp";

    private AuthService authService;

    @Override
    public void init() throws ServletException {
        Object attribute = getServletContext().getAttribute(
                ApplicationContextListener.USER_REPOSITORY_ATTRIBUTE);
        if (!(attribute instanceof UserRepository userRepository)) {
            throw new ServletException("Репозиторий пользователей не настроен");
        }

        authService = new AuthService(userRepository);
    }

    // При открытии страницы передаём запрос JSP с формой входа.
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher(LOGIN_JSP).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // читаем поля и просим сервер проверить пароль
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String email = request.getParameter("email");
        Optional<User> user;
        try {
            // Сервис загружает аккаунт и проверяет пароль по хешу из базы.
            user = authService.authenticate(email, request.getParameter("password"));
        } catch (SQLException exception) {
            LOGGER.error("Не удалось проверить данные для входа", exception);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Вход временно недоступен.");
            return;
        }

        // При неверных данных показываем сообщение и сохраняем введённую почту в форме.
        if (user.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("error", "Неверная почта или пароль.");
            request.setAttribute("email", email);
            request.getRequestDispatcher(LOGIN_JSP).forward(request, response);
            return;
        }

        // сам ВХОД

        HttpSession session = request.getSession();
        // После успешного входа обновляем идентификатор сессии.
        request.changeSessionId();
        // Записываем ID вошедшего пользователя. Фильтр проверит этот атрибут на следующих запросах.
        session.setAttribute(USER_ID_ATTRIBUTE, user.get().id());

        LOGGER.info("Пользователь вошёл в систему");
        // Открываем календарь новым запросом после успешного входа.
        response.setStatus(HttpServletResponse.SC_SEE_OTHER);
        response.setHeader("Location", request.getContextPath() + "/calendar");
    }
}