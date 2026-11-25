<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>VisualCalendar</title>
</head>
<body>
<h1><c:out value="${pageTitle}" /></h1>

<c:url var="previousWeekUrl" value="/calendar">
    <c:param name="week" value="${previousWeek}" />
</c:url>
<c:url var="nextWeekUrl" value="/calendar">
    <c:param name="week" value="${nextWeek}" />
</c:url>

<nav aria-label="Переключение недель">
    <a href="<c:out value='${previousWeekUrl}' />">← Предыдущая неделя</a>
    <a href="<c:out value='${nextWeekUrl}' />">Следующая неделя →</a>
</nav>

<ul>
    <c:forEach var="day" items="${weekDays}">
        <li><c:out value="${day}" /></li>
    </c:forEach>
</ul>
</body>
</html>