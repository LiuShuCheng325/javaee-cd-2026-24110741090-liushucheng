<%-- ============================================================
     公共布局头（静态包含）：统一页面骨架，避免每个页面重复
       <!DOCTYPE> / <head> / css / 侧边栏 / 顶栏 / <main class="page">
     用法：页面在 include 之前用 c:set 设置 pageTitle（必填）与 activeNav；
           页面正文直接从 <main class="page"> 内部开始写，结尾用
           <%@ include file="/common/layout-bottom.jsp" %> 收尾。
     说明：这里使用静态包含 <%@ include %> 而不是 <jsp:include>，
           因为 ctx / user / activeNav / qs 等是 page 作用域变量，
           动态包含无法共享 page 作用域，且静态包含只在翻译期展开一次，无运行期开销。
     依赖：common/css.jsp、common/sidebar.jsp、common/navbar.jsp
     ============================================================ --%>
<%@ page contentType="text/html;charset=UTF-8" language="java" isELIgnored="false" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:if test="${empty sessionScope.user}">
    <c:redirect url="/login.jsp"/>
</c:if>
<c:set var="ctx" value="${pageContext.request.contextPath}" scope="page"/>
<c:set var="user" value="${sessionScope.user}" scope="page"/>
<c:if test="${empty pageTitle}">
    <c:set var="pageTitle" value="首页仪表盘" scope="page"/>
</c:if>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>${fn:escapeXml(pageTitle)} · 实验室设备借用管理系统</title>
    <%@ include file="/common/css.jsp" %>
</head>
<body>
<div class="app-shell">
    <%@ include file="/common/sidebar.jsp" %>
    <div class="main">
        <%@ include file="/common/navbar.jsp" %>

        <main class="page">
