<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="security" uri="http://www.springframework.org/security/tags"%>

<security:authorize access="hasAuthority('USER')" var="signedIn"/>
<c:choose>
    <c:when test="${signedIn}">
        <li class="nav-item">
            <details class="account-menu">
                <summary class="nav-link">Личный кабинет</summary>
                <div class="account-links bg-white border rounded">
                    <a class="dropdown-item" href="<c:url value='/my-profile'/>">Мой профиль</a>
                    <a class="dropdown-item" href="<c:url value='/my-profile/course-submissions'/>">Мои заявки на курсы</a>
                    <a class="dropdown-item" href="<c:url value='/my-reviews'/>">Мои отзывы</a>
                    <c:if test="${requestScope.moderatorAssigned}">
                        <div class="dropdown-divider"></div>
                        <a class="dropdown-item" href="<c:url value='/admin/courses'/>">Модерация курсов</a>
                        <a class="dropdown-item" href="<c:url value='/admin/reviews'/>">Модерация отзывов</a>
                    </c:if>
                    <div class="dropdown-divider"></div>
                    <form action="<c:url value='/sign-out'/>" method="post">
                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                        <button type="submit" class="dropdown-item">Выйти</button>
                    </form>
                </div>
            </details>
        </li>
    </c:when>
    <c:otherwise>
        <li class="nav-item"><a class="nav-link" href="<c:url value='/sign-in'/>">Авторизоваться</a></li>
    </c:otherwise>
</c:choose>
