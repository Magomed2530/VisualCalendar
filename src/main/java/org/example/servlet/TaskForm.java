// Подготавливает список тегов для общей формы создания и редактирования задачи.

package org.example.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.service.TaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class TaskForm {

    private static final Logger LOGGER = LoggerFactory.getLogger(TaskForm.class);
    private static final String FORM_JSP = "/WEB-INF/jsp/tasks/form.jsp";

    private TaskForm() {
    }

    static List<String> selectedTagNames(HttpServletRequest request) {
        String[] values = request.getParameterValues("tagNames");
        return values == null ? List.of() : List.of(values);
    }

    static void show(TaskService taskService, HttpServletRequest request, HttpServletResponse response,
                     long userId, List<String> tagNames, String newTag) throws ServletException, IOException {
        try {
            request.setAttribute("availableTags", taskService.findTagNames(userId));
        } catch (SQLException exception) {
            LOGGER.error("Не удалось загрузить теги пользователя", exception);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Список тегов временно недоступен.");
            return;
        }

        // Помечаем сохранённые или только что отмеченные теги для общей JSP.
        Map<String, Boolean> selectedTags = new HashMap<>();
        tagNames.forEach(name -> selectedTags.put(name, true));
        request.setAttribute("selectedTags", selectedTags);
        request.setAttribute("newTag", newTag);
        request.getRequestDispatcher(FORM_JSP).forward(request, response);
    }
}
