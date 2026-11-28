<%--
    Страница регистрации. Передаёт введённые данные в RegisterServlet и показывает ошибку или подтверждение создания аккаунта.
--%><%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Регистрация — VisualCalendar</title>
    <c:url var="authCss" value="/assets/css/auth.css" />
    <link rel="stylesheet" href="<c:out value='${authCss}' />">
</head>
<body class="auth-page">
<main class="auth-card">
    <h1>Регистрация</h1>
    <%-- Показываем подтверждение после успешной регистрации или сообщение об ошибке. --%>
    <c:if test="${registered}">
        <p role="status">Аккаунт создан.</p>
    </c:if>
    <c:if test="${not empty error}">
        <p role="alert"><c:out value="${error}" /></p>
    </c:if>

    <%-- Собираем почту, имя и пароль. Проверки в браузере дополняют проверки на сервере. --%>
    <form method="post" action="<c:out value='${pageContext.request.contextPath}' />/register">
        <p>
            <label for="email">Email</label><br>
            <input id="email" name="email" type="email" maxlength="254" autocomplete="email"
                   value="<c:out value='${email}' />" required>
        </p>
        <p>
            <label for="username">Имя пользователя</label><br>
            <input id="username" name="username" maxlength="100" autocomplete="username"
                   value="<c:out value='${username}' />" required>
        </p>
        <p>
            <label for="password">Пароль</label><br>
            <input id="password" name="password" type="password" autocomplete="new-password"
                   aria-describedby="password-hint" required><br>
            <small id="password-hint">От 15 до 128 символов</small>
        </p>
        <button type="submit">Зарегистрироваться</button>
    </form>
    <%-- Даём пользователю перейти к входу, когда аккаунт уже создан. --%>
    <c:url var="loginUrl" value="/login" />
    <p class="auth-footer">
        Уже есть аккаунт? <a href="<c:out value='${loginUrl}' />">Войти</a>
    </p>
</main>
</body>
</html>