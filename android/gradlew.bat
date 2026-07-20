@echo off
set DIR=%~dp0
java "%DIR%gradle\wrapper\Bootstrap.java" %*
exit /b %ERRORLEVEL%
