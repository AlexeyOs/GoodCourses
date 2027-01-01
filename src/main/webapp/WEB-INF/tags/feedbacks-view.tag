<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>

<div class="card">
    <div class="card-header">Отзывы</div>
    <div class="card-body">
        <c:if test="${empty feedbacks}"><p>Опубликованных отзывов на этой странице пока нет.</p></c:if>
        <c:forEach var="feedback" items="${feedbacks}">
            <table class="table table-bordered">
                <tbody>
                <tr>
                    <td>
                        <p class="course-feedback-rating mb-2">
                            <strong>Оценка:</strong>
                            <c:choose>
                                <c:when test="${not empty feedback.rating}"><c:out value="${feedback.rating}" /> из 5</c:when>
                                <c:otherwise>Без оценки</c:otherwise>
                            </c:choose>
                        </p>
                        <div class="course-feedback-text"><c:out value="${feedback.description}" /></div>
                    </td>
                </tr>
                </tbody>
            </table>
        </c:forEach>
        <c:if test="${reviewPage.totalPages > 1}">
            <nav aria-label="Отзывы о курсе">
                <c:if test="${not reviewPage.first}"><a href="?page=${reviewPage.number - 1}">Предыдущие отзывы</a></c:if>
                <c:if test="${not reviewPage.last}"><a href="?page=${reviewPage.number + 1}">Следующие отзывы</a></c:if>
            </nav>
        </c:if>
    </div>
</div>
