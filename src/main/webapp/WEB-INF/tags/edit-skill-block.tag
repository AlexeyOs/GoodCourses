<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true"%>
<%@ taglib prefix="c" 		uri="jakarta.tags.core"%>
<%@ taglib prefix="form" 	uri="http://www.springframework.org/tags/form"%>
<%@ taglib prefix="resume"	tagdir="/WEB-INF/tags"%>

<%@ attribute name="index" required="true" type="java.lang.Object"%>
<%@ attribute name="skill" required="false" type="net.os.goodcourses.entity.Skill"%>
<%@ attribute name="showErrors" required="false" type="java.lang.Boolean"%>

<div id="ui-item-${index }" class="row ui-item skill-item">
	<div class="col-xs-5 col-sm-4 col-md-2 form-group">
		<input type="hidden" name="items[${index }].id" value="${skill.id }" />
		<select name="items[${index }].category" class="form-control">
			<c:forEach var="category" items="${skillCategories }">
				<option value="<c:out value='${category.category}' />" ${category.category == skill.category ? ' selected="selected"' : ''}><c:out value="${category.category}" /></option>
			</c:forEach>
		</select>
	</div>
	<div class="col-xs-7 col-sm-8 col-md-10 value-container">
		<button type="button" class="close js-remove-skill" aria-label="Удалить навык">
			<span aria-hidden="true">&times;</span>
		</button>
		<textarea name="items[${index }].value" class="form-control pull-right" required="required" rows="2"><c:out value="${skill.value}" /></textarea>
	</div>
</div>
<div class="row skill-delim" >
	<div class="col-xs-offset-5 col-sm-offset-4 col-md-offset-2 col-xs-7 col-sm-8 col-md-10" style="padding-left:0px;">
		<c:if test="${showErrors ne false}">
			<form:errors path="items[${index }].value" cssClass="alert alert-danger" element="div" />
			<form:errors path="items[${index }].category" cssClass="alert alert-danger" element="div" />
		</c:if>
	</div>
</div>
