<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<div class="card small-center-block">
    <h1 class="card-header h4">Подтвердите вход в админку</h1>
    <div class="card-body">
        <p>Для модерации курсов и отзывов введите пароль своего аккаунта.</p>
        <form method="post" action="<c:url value='/admin/confirm-password'/>">
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
            <div class="form-group">
                <label for="moderator-password">Пароль</label>
                <input id="moderator-password" name="password" type="password" required
                       class="form-control" autocomplete="current-password">
                <c:if test="${passwordError}"><span class="text-danger" role="alert">Неверный пароль</span></c:if>
            </div>
            <button type="submit" class="btn btn-primary">Подтвердить вход</button>
        </form>
    </div>
</div>
