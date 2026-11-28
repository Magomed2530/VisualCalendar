<%--
    Страница входа. Показывает форму с почтой и паролем и выводит сообщение об ошибке, полученное от LoginServlet.
--%><%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Вход — VisualCalendar</title>
    <c:url var="authCss" value="/assets/css/auth.css" />
    <link rel="stylesheet" href="<c:out value='${authCss}' />">
</head>
<body class="auth-page">
<main class="auth-card">
    <h1>Вход</h1>
    <%-- Показываем сообщение, если LoginServlet вернул ошибку. --%>
    <c:if test="${not empty error}">
        <p role="alert"><c:out value="${error}" /></p>
    </c:if>

    <%-- Строим адреса с учётом того, под каким путём Tomcat запустил приложение. --%>
    <c:url var="loginUrl" value="/login" />
    <c:url var="registerUrl" value="/register" />
    <%-- Отправляем почту и пароль на вход. После ошибки форма подставляет только почту. --%>
    <form method="post" action="<c:out value='${loginUrl}' />">
        <p>
            <label for="email">Email</label><br>
            <input id="email" name="email" type="email" maxlength="254" autocomplete="username"
                   value="<c:out value='${email}' />" required>
        </p>
        <p>
            <label for="password">Пароль</label><br>
            <input id="password" name="password" type="password" autocomplete="current-password" required>
        </p>
        <button type="submit">Войти</button>
    </form>
    <p class="auth-footer"><a href="<c:out value='${registerUrl}' />">Зарегистрироваться</a></p>
</main>
</body>
</html>