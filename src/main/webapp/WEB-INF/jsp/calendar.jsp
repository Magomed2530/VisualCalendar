<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!doctype html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>VisualCalendar</title>
    <c:url var="calendarCss" value="/assets/css/calendar.css">
        <c:param name="v" value="2" />
    </c:url>
    <link rel="stylesheet" href="<c:out value='${calendarCss}' />">
</head>
<body>
<main class="calendar-page">
    <c:url var="previousWeekUrl" value="/calendar">
        <c:param name="week" value="${previousWeek}" />
    </c:url>
    <c:url var="nextWeekUrl" value="/calendar">
        <c:param name="week" value="${nextWeek}" />
    </c:url>
    <c:set var="dayNames" value="${fn:split('Пн,Вт,Ср,Чт,Пт,Сб,Вс', ',')}" />

    <header class="calendar-toolbar">
        <h1><c:out value="${pageTitle}" /></h1>
        <nav class="week-nav" aria-label="Действия календаря">
            <a href="<c:out value='${previousWeekUrl}' />">← Предыдущая неделя</a>
            <a href="<c:out value='${nextWeekUrl}' />">Следующая неделя →</a>
            <c:url var="createTaskUrl" value="/calendar/tasks/new" />
            <a href="<c:out value='${createTaskUrl}' />">+ Добавить задачу</a>
        </nav>

        <c:url var="logoutUrl" value="/logout" />
        <form class="logout-form" method="post" action="<c:out value='${logoutUrl}' />">
            <button type="submit">
                <span class="logout-icon" aria-hidden="true"></span>
                Выйти
            </button>
        </form>
    </header>

    <c:if test="${not empty tasks}">
        <section aria-labelledby="week-tasks">
            <h2 id="week-tasks">Задачи на неделю</h2>
            <ul>
                <c:forEach var="task" items="${tasks}">
                    <li>
                        <strong><c:out value="${task.title}" /></strong>
                        · <c:out value="${fn:replace(task.startAt, 'T', ' ')}" />
                        — <c:out value="${fn:replace(task.endAt, 'T', ' ')}" />
                    </li>
                </c:forEach>
            </ul>
        </section>
    </c:if>

    <div class="calendar-scroll" role="region" aria-label="Недельный календарь" tabindex="0">
        <div class="calendar-grid">
            <div class="calendar-heading">Время</div>
            <c:forEach var="day" items="${weekDays}" varStatus="dayStatus">
                <div class="calendar-heading">
                    <strong><c:out value="${dayNames[dayStatus.index]}" /></strong>
                    <time datetime="${day}"><c:out value="${day}" /></time>
                </div>
            </c:forEach>

            <div class="calendar-hours">
                <c:forEach var="hour" begin="0" end="23">
                    <div class="calendar-hour">${hour lt 10 ? '0' : ''}${hour}:00</div>
                </c:forEach>
            </div>

            <c:forEach var="day" items="${weekDays}">
                <div class="calendar-day">
                    <c:forEach var="hour" begin="0" end="23">
                        <div class="calendar-slot" aria-hidden="true"></div>
                    </c:forEach>
                </div>
            </c:forEach>
        </div>
    </div>
</main>
</body>
</html>