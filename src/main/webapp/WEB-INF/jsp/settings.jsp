<%--
    Страница настроек аккаунта. Показывает сохранённый режим сетки, высоту строк и цвет фона и отправляет выбранные значения в SettingsServlet.
--%><%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="ru" data-theme="${userSettings.theme}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Настройки — VisualCalendar</title>
    <c:url var="authCss" value="/assets/css/auth.css">
        <c:param name="v" value="2" />
    </c:url>
    <c:url var="themeCss" value="/assets/css/dark.css" />
    <link rel="stylesheet" href="<c:out value='${authCss}' />">
    <link rel="stylesheet" href="<c:out value='${themeCss}' />">
</head>
<body class="auth-page">
<main class="auth-card">
    <h1>Настройки</h1>
    <c:if test="${not empty error}">
        <p role="alert"><c:out value="${error}" /></p>
    </c:if>

    <%-- Готовим адрес отправки настроек и ссылку назад на открытую неделю. --%>
    <c:url var="settingsUrl" value="/calendar/settings" />
    <c:url var="calendarUrl" value="/calendar">
        <c:param name="week" value="${calendarWeek}" />
    </c:url>
    <%-- Передаём режим сетки, цвет фона, высоту строк и дату недели в SettingsServlet. --%>
    <form method="post" action="<c:out value='${settingsUrl}' />">
        <input type="hidden" name="week" value="${calendarWeek}">
        <p>
            <label for="theme">Режим сетки</label>
            <select id="theme" name="theme">
                <%-- Помечаем сохранённый вариант темы как выбранный. Для высоты строк действует то же правило. --%>
                <option value="LIGHT"${userSettings.theme eq 'LIGHT' ? ' selected' : ''}>Дневной (белая сетка)</option>
                <option value="DARK"${userSettings.theme eq 'DARK' ? ' selected' : ''}>Ночной (чёрная сетка)</option>
            </select>
        </p>
        <p>
            <label for="background-color">Цвет фона вокруг сетки</label>
            <input id="background-color" name="backgroundColor" type="color"
                   value="<c:out value='${userSettings.backgroundColor}' />" required>
        </p>
        <p>
            <label for="density">Высота строк календаря</label>
            <select id="density" name="density" aria-describedby="density-help">
                <option value="COMPACT"${userSettings.density eq 'COMPACT' ? ' selected' : ''}>Компактная</option>
                <option value="STANDARD"${userSettings.density eq 'STANDARD' ? ' selected' : ''}>Обычная</option>
                <option value="ROOMY"${userSettings.density eq 'ROOMY' ? ' selected' : ''}>Высокая</option>
            </select>
            <small id="density-help">Чем выше строки, тем больше места в карточках задач.</small>
        </p>
        <button type="submit">Сохранить настройки</button>
    </form>

    <p class="auth-footer"><a href="<c:out value='${calendarUrl}' />">Вернуться в календарь</a></p>
</main>
</body>
</html>
