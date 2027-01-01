<%@ page pageEncoding="UTF-8" contentType="text/html; charset=UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>

<div class="card my-reviews">
    <div class="card-header">
        <i class="fa fa-comments"></i> Мои отзывы
    </div>
    <div class="card-body">
        <c:if test="${feedbackSubmitted}"><p class="alert alert-success" role="status">Отзыв отправлен на модерацию.</p></c:if>
        <c:choose>
            <c:when test="${empty reviews.content}">
                <div class="text-center my-reviews-empty">
                    <p class="text-muted">Вы ещё не оставляли отзывы.</p>
                    <a class="btn btn-primary" href="${pageContext.request.contextPath}/courses">
                        Перейти к списку курсов
                    </a>
                </div>
            </c:when>
            <c:otherwise>
                <c:forEach var="review" items="${reviews.content}">
                    <article class="card my-review-item">
                        <div class="card-header">
                            <h5 class="mb-0"><c:out value="${review.course.subjectOfStudy}" /></h5>
                        </div>
                        <div class="card-body">
                            <dl class="row mb-3">
                                <dt class="col-sm-3">Статус</dt>
                                <dd class="col-sm-9"><c:out value="${review.moderationStatus.label}"/></dd>
                                <c:if test="${not empty review.decisionReason}">
                                    <dt class="col-sm-3">Причина</dt><dd class="col-sm-9"><c:out value="${review.decisionReason}"/></dd>
                                </c:if>
                                <dt class="col-sm-3">Платформа</dt>
                                <dd class="col-sm-9"><c:out value="${review.course.platform}" /></dd>
                                <dt class="col-sm-3">Автор курса</dt>
                                <dd class="col-sm-9"><c:out value="${review.course.author}" /></dd>
                                <dt class="col-sm-3">Оценка</dt>
                                <dd class="col-sm-9">
                                    <c:choose>
                                        <c:when test="${not empty review.proposedRevision.rating}"><c:out value="${review.proposedRevision.rating}" /> из 5</c:when>
                                        <c:otherwise>Без оценки</c:otherwise>
                                    </c:choose>
                                </dd>
                                <dt class="col-sm-3">Дата создания</dt>
                                <dd class="col-sm-9"><fmt:formatDate value="${review.startDate}" pattern="dd.MM.yyyy HH:mm" /></dd>
                                <c:if test="${not empty review.lastUpdate}">
                                    <dt class="col-sm-3">Дата изменения</dt>
                                    <dd class="col-sm-9"><fmt:formatDate value="${review.lastUpdate}" pattern="dd.MM.yyyy HH:mm" /></dd>
                                </c:if>
                            </dl>
                            <div class="my-review-text"><c:out value="${review.proposedRevision.description}" /></div>
                            <c:if test="${not empty review.publishedRevision and review.publishedRevision.id ne review.proposedRevision.id}">
                                <h6>Одобренная редакция</h6>
                                <p><c:out value="${review.publishedRevision.description}"/></p>
                                <p>Оценка: <c:out value="${review.publishedRevision.rating}" default="Без оценки"/></p>
                            </c:if>
                            <c:if test="${not review.course.published}"><p>Курс скрыт из каталога.</p></c:if>
                            <div class="my-review-actions">
                                <c:if test="${review.course.published}"><a class="btn btn-outline-primary" href="${pageContext.request.contextPath}/course/${review.course.id}">Перейти к курсу</a></c:if>
                                <a class="btn btn-primary" href="${pageContext.request.contextPath}/my-reviews/${review.id}/edit">Редактировать</a>
                                <details><summary>Удалить отзыв</summary>
                                <p>Все редакции будут удалены. Опубликованная оценка исчезнет из рейтинга.</p>
                                <form class="d-inline" action="${pageContext.request.contextPath}/my-reviews/${review.id}/delete" method="post">
                                    <input type="hidden" name="expectedVersion" value="${review.version}" />
                                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}" />
                                    <button class="btn btn-danger" type="submit">Подтвердить удаление</button>
                                </form></details>
                            </div>
                        </div>
                    </article>
                </c:forEach>

                <c:if test="${reviews.totalPages > 1}">
                    <nav class="my-reviews-pagination" aria-label="Навигация по отзывам">
                        <ul class="pagination justify-content-center">
                            <li class="page-item ${reviews.first ? 'disabled' : ''}">
                                <c:choose>
                                    <c:when test="${reviews.first}"><span class="page-link">Предыдущая</span></c:when>
                                    <c:otherwise><a class="page-link" href="${pageContext.request.contextPath}/my-reviews?page=${reviews.number - 1}">Предыдущая</a></c:otherwise>
                                </c:choose>
                            </li>
                            <li class="page-item disabled"><span class="page-link">Страница ${reviews.number + 1} из ${reviews.totalPages}</span></li>
                            <li class="page-item ${reviews.last ? 'disabled' : ''}">
                                <c:choose>
                                    <c:when test="${reviews.last}"><span class="page-link">Следующая</span></c:when>
                                    <c:otherwise><a class="page-link" href="${pageContext.request.contextPath}/my-reviews?page=${reviews.number + 1}">Следующая</a></c:otherwise>
                                </c:choose>
                            </li>
                        </ul>
                    </nav>
                </c:if>
            </c:otherwise>
        </c:choose>
    </div>
</div>
