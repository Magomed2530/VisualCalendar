<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <title>VisualCalendar</title>
</head>
<body>
<h1><c:out value="${pageTitle}" /></h1>
<ul>
    <c:forEach var="day" items="${weekDays}">
        <li><c:out value="${day}" /></li>
    </c:forEach>
</ul>
</body>
</html>