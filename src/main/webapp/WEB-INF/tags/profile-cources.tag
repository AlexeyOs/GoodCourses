<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>

<div class="card">
	<div class="card-header">
		<i class="fa fa-book"></i> Courses
		<c:if test="${canEdit}">
			<a class="btn btn-primary btn-sm pull-right" href="${pageContext.request.contextPath}/edit/courses">
				<i class="fa fa-pencil"></i> Редактировать
			</a>
		</c:if>
	</div>
	<c:if test="${not empty profileCourses}">
		<div class="card-body">
			<c:forEach var="course" items="${profileCourses}">
			<div class="timeline-heading">
				<h4 class="timeline-title"><a href="${pageContext.request.contextPath}/course/${course.id}"><c:out value="${course.subjectOfStudy}" /></a></h4>
				<p><c:out value="${course.platform}" /><c:if test="${not empty course.author}"> — <c:out value="${course.author}" /></c:if></p>
				<p>
					<small class="dates"><i class="fa fa-calendar"></i> <strong>Finish Date:</strong> <strong class="label label-danger">${course.finishDate}</strong> </small>
				</p>
			</div>
			</c:forEach>
		</div>
	</c:if>
	<c:if test="${empty profileCourses}">
		<p class="card-body mb-0">В профиле пока нет опубликованных курсов.</p>
	</c:if>
</div>
