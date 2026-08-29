@echo off
rem ==============================================================================
rem Gradle Startup Script for Windows with Self-Bootstrapping Wrapper
rem ==============================================================================

setlocal

set DIRNAME=%~dp0
if "%DIRNAME%" == "" set DIRNAME=.
set APP_BASE_NAME=%~n0
set APP_HOME=%DIRNAME%

rem Check if Gradle is installed globally
where gradle >nul 2>nul
if %ERRORLEVEL% == 0 (
    gradle %*
    goto end
)

set WRAPPER_JAR=%APP_HOME%gradle\wrapper\gradle-wrapper.jar

rem Auto-download wrapper jar if missing
if not exist "%WRAPPER_JAR%" (
    echo [GradleWrapper] Downloading Gradle Wrapper...
    if not exist "%APP_HOME%gradle\wrapper" mkdir "%APP_HOME%gradle\wrapper"
    powershell -NoProfile -ExecutionPolicy Bypass -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; (New-Object Net.WebClient).DownloadFile('https://raw.githubusercontent.com/gradle/gradle/v8.7.0/gradle/wrapper/gradle-wrapper.jar', '%WRAPPER_JAR%')"
)

if defined JAVA_HOME (
    set JAVACMD=%JAVA_HOME%\bin\java.exe
) else (
    set JAVACMD=java.exe
)

"%JAVACMD%" -version >nul 2>&1
if %ERRORLEVEL% neq 0 (
    echo ERROR: Java is not found. Please install Java 17 or Java 21.
    exit /b 1
)

set CLASSPATH=%WRAPPER_JAR%
set DEFAULT_JVM_OPTS=-Xmx1024m -Dfile.encoding=UTF-8

"%JAVACMD%" %DEFAULT_JVM_OPTS% -classpath "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*

:end
endlocal
