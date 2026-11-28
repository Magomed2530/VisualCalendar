// Защищает календарь и вложенные маршруты. Проверяет сессию и передаёт ID вошедшего пользователя сервлету.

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

// Маска /calendar/* защищает и сам /calendar, и вложенный адрес /calendar/tasks/new
@WebFilter("/calendar/*")
public class AuthenticationFilter extends HttpFilter {

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // Ищем существующую сессию. Если гость открыл календарь, новая сессия здесь не создаётся.
        HttpSession session = request.getSession(false);

        // если ГОСТЬ
        if (session == null || !(session.getAttribute(LoginServlet.USER_ID_ATTRIBUTE) instanceof Long userId)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        // если вошедший пользователь, то передаем запрос следующему
        // обработчику, но фильтров больше нет, так что сразу сервлету пойдет
        // Кладём ID в текущий запрос. Сервлеты используют это значение при обращении к задачам и настройкам.
        request.setAttribute(LoginServlet.USER_ID_ATTRIBUTE, userId);
        chain.doFilter(request, response);
    }
}