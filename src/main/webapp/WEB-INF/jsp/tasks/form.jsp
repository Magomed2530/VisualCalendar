<%--
    Общая форма создания и редактирования задачи. При редактировании показывает сохранённые поля и отдельную кнопку удаления.
--%><%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="editing" value="${not empty taskId}" />
<c:set var="formTitle" value="${editing ? 'Редактирование задачи' : 'Новая задача'}" />
<!doctype html>
<html lang="ru" data-theme="${userSettings.theme}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${formTitle}" /> — VisualCalendar</title>
    <c:url var="authCss" value="/assets/css/auth.css">
        <c:param name="v" value="4" />
    </c:url>
    <link rel="stylesheet" href="<c:out value='${authCss}' />">
    <c:url var="themeCss" value="/assets/css/dark.css" />
    <link rel="stylesheet" href="<c:out value='${themeCss}' />">
    <c:if test="${editing}">
        <c:url var="calendarJs" value="/assets/js/calendar.js" />
        <script src="<c:out value='${calendarJs}' />" defer></script>
    </c:if>
</head>
<body class="auth-page">
<main class="auth-card">
    <h1><c:out value="${formTitle}" /></h1>
    <c:if test="${not empty error}">
        <p role="alert"><c:out value="${error}" /></p>
    </c:if>

    <%-- Выбираем маршрут создания или редактирования по наличию ID задачи. --%>
    <c:url var="taskFormUrl" value="${editing ? '/calendar/tasks/edit' : '/calendar/tasks/new'}" />
    <c:url var="calendarUrl" value="/calendar">
        <c:if test="${editing}">
            <c:param name="week" value="${calendarWeek}" />
        </c:if>
    </c:url>
    <%-- Отправляем поля задачи. Для существующей записи дополнительно передаём скрытый ID. --%>
    <form method="post" action="<c:out value='${taskFormUrl}' />">
        <c:if test="${editing}">
            <input type="hidden" name="taskId" value="${taskId}">
        </c:if>
        <p>
            <label for="title">Название</label>
            <input id="title" name="title" type="text" maxlength="120"
                   value="<c:out value='${title}' />" required>
        </p>
        <p>
            <label for="description">Описание</label>
            <textarea id="description" name="description" rows="3" maxlength="1000"><c:out value="${description}" /></textarea>
        </p>
        <p>
            <label for="start">Начало</label>
            <input id="start" name="start" type="datetime-local" step="60"
                   value="<c:out value='${start}' />" required>
        </p>
        <p>
            <label for="end">Окончание</label>
            <input id="end" name="end" type="datetime-local" step="60"
                   value="<c:out value='${end}' />" required>
        </p>
        <p>
            <label for="color">Цвет</label>
            <input id="color" name="color" type="color" value="<c:out value='${color}' />" required>
        </p>
        <fieldset class="task-tags">
            <legend>Теги задачи (необязательно)</legend>
            <c:if test="${not empty availableTags}">
                <div class="task-tag-options">
                    <c:forEach var="tagName" items="${availableTags}">
                        <label class="task-tag-option">
                            <input type="checkbox" name="tagNames"
                                   value="<c:out value='${tagName}' />"${selectedTags[tagName] ? ' checked' : ''}>
                            <span><c:out value="${tagName}" /></span>
                        </label>
                    </c:forEach>
                </div>
            </c:if>
            <p>
                <label for="new-tag">Новый тег</label>
                <input id="new-tag" name="newTag" type="text"
                       value="<c:out value='${newTag}' />" placeholder="Например, Спорт">
            </p>
        </fieldset>
        <button type="submit"><c:out value="${editing ? 'Сохранить изменения' : 'Сохранить задачу'}" /></button>
    </form>

    <c:if test="${editing}">
        <c:url var="deleteTaskUrl" value="/calendar/tasks/delete" />
        <%-- Удаление отправляется своей формой, чтобы браузер проверял поля задачи только при сохранении. --%>
        <form class="task-delete-form task-edit-delete" method="post" action="<c:out value='${deleteTaskUrl}' />">
            <input type="hidden" name="taskId" value="${taskId}">
            <button class="task-delete-button" type="submit">
                <span class="task-delete-icon" aria-hidden="true"></span>
                Удалить задачу
            </button>
        </form>
    </c:if>

    <p class="auth-footer"><a href="<c:out value='${calendarUrl}' />">Вернуться в календарь</a></p>
</main>
</body>
</html>