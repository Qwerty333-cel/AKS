<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
<xsl:output method="html" encoding="UTF-8"/>
<xsl:template match="/">
<html lang="ru">
<head><title>Кампус · XML</title><meta name="viewport" content="width=device-width,initial-scale=1"/>
<style>body{background:#f6faf9;color:#203539;font:16px/1.6 Arial,sans-serif;max-width:800px;margin:3em auto;padding:0 16px}a{color:#087765;margin-right:1em}article{background:white;border:1px solid #dee9e4;margin:1em 0;padding:1em;border-radius:12px;overflow-wrap:anywhere}h3{margin:0 0 .5em}</style></head>
<body>
<h1>Кампус · Каталог</h1>
<nav><a href="/">Деканат</a><a href="/api/students?format=xml">Студенты</a><a href="/api/groups?format=xml">Группы</a></nav>
<xsl:choose>
<xsl:when test="/*/message"><p><xsl:value-of select="/*/message"/></p></xsl:when>
<xsl:when test="/*/id or /*/item"><xsl:apply-templates select="/*[id]|/*/item"/></xsl:when>
<xsl:otherwise><p>Список пуст.</p></xsl:otherwise>
</xsl:choose>
</body></html>
</xsl:template>
<xsl:template match="*[id]">
<article>
<xsl:choose>
<xsl:when test="groupId">
<h3><a href="/api/students/{id}?format=xml"><xsl:value-of select="name"/></a></h3>
<div>Возраст — <xsl:value-of select="age"/></div>
<div>Почта — <xsl:value-of select="email"/></div>
<div>Основа — <xsl:choose><xsl:when test="funding='BUDGET'">бюджет</xsl:when><xsl:otherwise>контракт</xsl:otherwise></xsl:choose></div>
<a href="/api/groups/{groupId}?format=xml">Группа № <xsl:value-of select="groupId"/></a>
</xsl:when>
<xsl:when test="code">
<h3><a href="/api/groups/{id}?format=xml"><xsl:value-of select="code"/></a></h3>
<div><xsl:value-of select="program"/> · <xsl:value-of select="course"/> курс</div>
<div>Куратор — <xsl:value-of select="curator"/></div>
<a href="/api/students?groupId={id}&amp;format=xml">Состав группы</a>
</xsl:when>
<xsl:otherwise><xsl:for-each select="*"><div><b><xsl:value-of select="name()"/></b> — <xsl:value-of select="."/></div></xsl:for-each></xsl:otherwise>
</xsl:choose>
</article>
</xsl:template>
</xsl:stylesheet>
