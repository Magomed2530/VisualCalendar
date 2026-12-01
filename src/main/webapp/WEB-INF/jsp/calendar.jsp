<%--
    Страница недельного календаря. Показывает навигацию, список задач с полными описаниями и карточки, расположенные по времени.
--%><%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!doctype html>
<html lang="ru" data-theme="${userSettings.theme}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>VisualCalendar</title>
    <c:url var="calendarCss" value="/assets/css/calendar.css">
        <c:param name="v" value="12" />
    </c:url>
    <link rel="stylesheet" href="<c:out value='${calendarCss}' />">
    <c:url var="themeCss" value="/assets/css/dark.css">
        <c:param name="v" value="5" />
    </c:url>
    <link rel="stylesheet" href="<c:out value='${themeCss}' />">
    <c:url var="calendarJs" value="/assets/js/calendar.js">
        <c:param name="v" value="3" />
    </c:url>
    <script src="<c:out value='${calendarJs}' />" defer></script>
</head>
<body class="calendar-background" style="--calendar-background: <c:out value='${userSettings.backgroundColor}' />;">
<main class="calendar-page">
    <%-- Формируем ссылки навигации по датам, которые передал CalendarServlet. --%>
    <c:url var="previousWeekUrl" value="/calendar">
        <c:param name="week" value="${previousWeek}" />
    </c:url>
    <c:url var="nextWeekUrl" value="/calendar">
        <c:param name="week" value="${nextWeek}" />
    </c:url>
    <c:set var="dayNames" value="${fn:split('Пн,Вт,Ср,Чт,Пт,Сб,Вс', ',')}" />

    <%-- В верхней панели выводим навигацию и основные действия пользователя. --%>
    <header class="calendar-toolbar">
        <h1><c:out value="${pageTitle}" /></h1>
        <nav class="week-nav" aria-label="Действия календаря">
            <a href="<c:out value='${previousWeekUrl}' />">← Предыдущая неделя</a>
            <a href="<c:out value='${nextWeekUrl}' />">Следующая неделя →</a>
            <c:url var="createTaskUrl" value="/calendar/tasks/new" />
            <a href="<c:out value='${createTaskUrl}' />">+ Добавить задачу</a>
            <c:url var="settingsUrl" value="/calendar/settings">
                <c:param name="week" value="${weekDays[0]}" />
            </c:url>
            <a href="<c:out value='${settingsUrl}' />">Настройки</a>
        </nav>

        <c:url var="logoutUrl" value="/logout" />
        <form class="logout-form" method="post" action="<c:out value='${logoutUrl}' />">
            <button type="submit">
                <span class="logout-icon" aria-hidden="true"></span>
                Выйти
            </button>
        </form>
    </header>

    <%-- Список недели доступен, когда в ней есть задачи. Здесь можно прочитать описание целиком. --%>
    <c:if test="${not empty tasks}">
        <c:url var="deleteTaskUrl" value="/calendar/tasks/delete" />
        <details class="calendar-task-list">
            <summary>Список задач на неделю</summary>
            <ul>
                <c:forEach var="task" items="${tasks}">
                    <li>
                        <strong><c:out value="${task.title}" /></strong>
                        · <c:out value="${fn:replace(task.startAt, 'T', ' ')}" />
                        — <c:out value="${fn:replace(task.endAt, 'T', ' ')}" />
                        <c:url var="editTaskUrl" value="/calendar/tasks/edit">
                            <c:param name="taskId" value="${task.id}" />
                        </c:url>
                        <a class="task-edit-link" href="<c:out value='${editTaskUrl}' />"
                           aria-label="Редактировать задачу <c:out value='${task.title}' />">Редактировать</a>
                        <form class="task-delete-form" method="post" action="<c:out value='${deleteTaskUrl}' />">
                            <input type="hidden" name="taskId" value="${task.id}">
                            <button type="submit" aria-label="Удалить задачу <c:out value='${task.title}' />">Удалить</button>
                        </form>
                        <c:if test="${not empty task.tagNames}">
                            <ul class="calendar-task-tag-list" aria-label="Теги задачи">
                                <c:forEach var="tagName" items="${task.tagNames}">
                                    <li><c:out value="${tagName}" /></li>
                                </c:forEach>
                            </ul>
                        </c:if>
                        <c:if test="${not empty task.description}">
                            <p class="calendar-task-notes"><c:out value="${task.description}" /></p>
                        </c:if>
                    </li>
                </c:forEach>
            </ul>
        </details>
    </c:if>

    <div class="calendar-scroll" role="region" aria-label="Недельный календарь" tabindex="0">
        <div class="calendar-grid" data-density="${userSettings.density}">
            <div class="calendar-heading">Время</div>
            <c:forEach var="day" items="${weekDays}" varStatus="dayStatus">
                <div class="calendar-heading">
                    <strong><c:out value="${dayNames[dayStatus.index]}" /></strong>
                    <time datetime="${day}"><c:out value="${day}" /></time>
                </div>
            </c:forEach>

            <%-- Рисуем шкалу времени с полуночи до конца дня. --%>
            <div class="calendar-hours">
                <c:forEach var="hour" begin="0" end="23">
                    <div class="calendar-hour">${hour lt 10 ? '0' : ''}${hour}:00</div>
                </c:forEach>
            </div>

            <%-- Для каждого дня создаём колонку с часовой сеткой. --%>
            <c:forEach var="day" items="${weekDays}">
                <div class="calendar-day">
                    <c:forEach var="hour" begin="0" end="23">
                        <div class="calendar-slot" aria-hidden="true"></div>
                    </c:forEach>
                    <%-- Выводим карточки этого дня. Стили берут минуты начала и длительности, которые посчитал CalendarService. --%>
                    <c:forEach var="card" items="${taskCardsByDay[day]}">
                        <c:url var="editTaskUrl" value="/calendar/tasks/edit">
                            <c:param name="taskId" value="${card.id}" />
                        </c:url>
                        <a class="calendar-task" href="<c:out value='${editTaskUrl}' />"
                           style="--task-start: ${card.startMinute}; --task-duration: ${card.durationMinutes}; --task-color: <c:out value='${card.color}' />;"
                           title="<c:out value='${card.title}' /> · <c:out value='${card.timeLabel}' />">
                            <strong class="calendar-task-title"><c:out value="${card.title}" /></strong>
                            <span class="calendar-task-time"><c:out value="${card.timeLabel}" /></span>
                            <c:if test="${not empty card.description}">
                                <span class="calendar-task-description"><c:out value="${card.description}" /></span>
                            </c:if>
                            <c:if test="${not empty card.tagNames}">
                                <span class="calendar-task-tag-names">
                                    <c:forEach var="tagName" items="${card.tagNames}" varStatus="tagPosition">
                                        <c:if test="${not tagPosition.first}"> · </c:if><c:out value="${tagName}" />
                                    </c:forEach>
                                </span>
                            </c:if>
                        </a>
                    </c:forEach>
                </div>
            </c:forEach>
        </div>
    </div>
</main>
</body>
</html>