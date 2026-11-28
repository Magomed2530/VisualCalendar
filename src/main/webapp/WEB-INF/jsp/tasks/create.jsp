<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Новая задача — VisualCalendar</title>
    <c:url var="authCss" value="/assets/css/auth.css" />
    <link rel="stylesheet" href="<c:out value='${authCss}' />">
</head>
<body class="auth-page">
<main class="auth-card">
    <h1>Новая задача</h1>
    <c:if test="${not empty error}">
        <p role="alert"><c:out value="${error}" /></p>
    </c:if>

    <c:url var="createTaskUrl" value="/calendar/tasks/new" />
    <c:url var="calendarUrl" value="/calendar" />
    <form method="post" action="<c:out value='${createTaskUrl}' />">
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
        <button type="submit">Сохранить задачу</button>
    </form>

    <p class="auth-footer"><a href="<c:out value='${calendarUrl}' />">Вернуться в календарь</a></p>
</main>
</body>
</html>