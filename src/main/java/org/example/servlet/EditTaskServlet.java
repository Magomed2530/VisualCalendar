// Обрабатывает редактирование задачи. GET заполняет форму из базы, а POST сохраняет изменения и открывает неделю с обновлённой задачей.

package org.example.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.listener.ApplicationContextListener;
import org.example.model.Task;
import org.example.service.TaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@WebServlet("/calendar/tasks/edit")
public class EditTaskServlet extends HttpServlet {

    private static final Logger LOGGER = LoggerFactory.getLogger(EditTaskServlet.class);

    private TaskService taskService;

    @Override
    public void init() throws ServletException {
        Object attribute = getServletContext().getAttribute(ApplicationContextListener.TASK_SERVICE_ATTRIBUTE);
        if (!(attribute instanceof TaskService service)) {
            throw new ServletException("Сервис задач не настроен");
        }
        taskService = service;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        long userId = (Long) request.getAttribute(LoginServlet.USER_ID_ATTRIBUTE);
        // При открытии формы ищем сохранённую задачу с учётом владельца.
        Task task = findTask(request, response, userId);
        if (task == null) {
            return;
        }

        // Подставляем текущие данные задачи в поля общей формы.
        request.setAttribute("title", task.title());
        request.setAttribute("description", task.description());
        // Поля даты и времени в форме показывают значения с точностью до минуты.
        request.setAttribute("start", task.startAt().truncatedTo(ChronoUnit.MINUTES).toString());
        request.setAttribute("end", task.endAt().truncatedTo(ChronoUnit.MINUTES).toString());
        request.setAttribute("color", task.color().toLowerCase(Locale.ROOT));
        forwardToForm(request, response, task, task.tagNames(), null);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());
        long userId = (Long) request.getAttribute(LoginServlet.USER_ID_ATTRIBUTE);
        // Перед записью повторно ищем задачу пользователя, чтобы обработать её удаление после открытия формы.
        Task existingTask = findTask(request, response, userId);
        if (existingTask == null) {
            return;
        }

        String title = request.getParameter("title");
        String description = request.getParameter("description");
        String start = request.getParameter("start");
        String end = request.getParameter("end");
        String color = request.getParameter("color");
        List<String> tagNames = TaskForm.selectedTagNames(request);
        String newTag = request.getParameter("newTag");

        try {
            // Проверяем новые значения и сохраняем их на месте прежней записи.
            Optional<Task> updated = taskService.update(userId, existingTask, title, description,
                    start, end, color, tagNames, newTag);
            if (updated.isEmpty()) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Задача не найдена.");
                return;
            }

            Task task = updated.get();
            LOGGER.info("Изменена задача с ID {}", task.id());
            // При переносе открываем неделю по новой дате начала.
            response.setStatus(HttpServletResponse.SC_SEE_OTHER);
            response.setHeader("Location", request.getContextPath()
                    + "/calendar?week=" + task.startAt().toLocalDate());
            return;
        } catch (IllegalArgumentException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("error", exception.getMessage());
        } catch (TaskService.TimeConflictException exception) {
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            request.setAttribute("error", exception.getMessage());
        } catch (SQLException exception) {
            LOGGER.error("Не удалось изменить задачу", exception);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Сохранение задачи временно недоступно.");
            return;
        }

        // После ошибки сохраняем введённые значения в форме, чтобы пользователь мог их исправить.
        request.setAttribute("title", title);
        request.setAttribute("description", description);
        request.setAttribute("start", start);
        request.setAttribute("end", end);
        request.setAttribute("color", color);
        forwardToForm(request, response, existingTask, tagNames, newTag);
    }

    private Task findTask(HttpServletRequest request, HttpServletResponse response, long userId)
            throws IOException {
        try {
            Optional<Task> task = taskService.findById(userId, request.getParameter("taskId"));
            if (task.isPresent()) {
                return task.get();
            }
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Задача не найдена.");
        } catch (IllegalArgumentException exception) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, exception.getMessage());
        } catch (SQLException exception) {
            LOGGER.error("Не удалось загрузить задачу для редактирования", exception);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Загрузка задачи временно недоступна.");
        }

        return null;
    }

    private void forwardToForm(HttpServletRequest request, HttpServletResponse response, Task task,
                               List<String> tagNames, String newTag)
            throws ServletException, IOException {
        // ID переключает JSP в режим редактирования, а дата используется в ссылке возврата.
        request.setAttribute("taskId", task.id());
        request.setAttribute("calendarWeek", task.startAt().toLocalDate());
        TaskForm.show(taskService, request, response, task.userId(), tagNames, newTag);
    }
}
