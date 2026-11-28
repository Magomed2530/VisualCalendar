// Загружает тему и высоту строк перед показом защищённой JSP. При ошибке чтения использует настройки по умолчанию.

package org.example.filter;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.listener.ApplicationContextListener;
import org.example.model.UserSettings;
import org.example.service.UserSettingsService;
import org.example.servlet.LoginServlet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.sql.SQLException;

@WebFilter(
        urlPatterns = {"/WEB-INF/jsp/calendar.jsp", "/WEB-INF/jsp/tasks/form.jsp", "/WEB-INF/jsp/settings.jsp"},
        dispatcherTypes = DispatcherType.FORWARD
)
public class UserSettingsFilter extends HttpFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserSettingsFilter.class);

    private UserSettingsService settingsService;

    @Override
    public void init(FilterConfig config) throws ServletException {
        super.init(config);
        // Берём общий сервис, который создал слушатель при запуске приложения.
        Object attribute = config.getServletContext().getAttribute(ApplicationContextListener.SETTINGS_SERVICE_ATTRIBUTE);
        if (!(attribute instanceof UserSettingsService service)) {
            throw new ServletException("Сервис настроек не настроен");
        }
        settingsService = service;
    }

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // Фильтр срабатывает перед отображением JSP. ID уже передан фильтром входа.
        UserSettings settings = UserSettings.DEFAULTS;
        if (request.getAttribute(LoginServlet.USER_ID_ATTRIBUTE) instanceof Long userId) {
            try {
                // Загружаем сохранённый выбор владельца активной сессии.
                settings = settingsService.get(userId);
            } catch (SQLException exception) {
                LOGGER.warn("Не удалось прочитать настройки пользователя, применены настройки по умолчанию", exception);
            }
        }

        // Передаём настройки шаблону, чтобы он выбрал тему и высоту строк.
        request.setAttribute("userSettings", settings);
        chain.doFilter(request, response);
    }
}
