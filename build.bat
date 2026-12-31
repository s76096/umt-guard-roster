@echo off
setlocal enabledelayedexpansion
rem Build the UMT Guard Roster prototype and deploy it to a local Apache Tomcat.
rem Requirements: JDK 8+ (javac on PATH or JAVA_HOME set) and Apache Tomcat 8.5/9.
set "ROOT=%~dp0"
if "%CATALINA_HOME%"=="" set "CATALINA_HOME=C:\xampp\tomcat"
if "%JAVA_HOME%"=="" (
  for /f "delims=" %%J in ('where javac 2^>nul') do set "JAVAC=%%J"
) else (
  set "JAVAC=%JAVA_HOME%\bin\javac.exe"
)
if "%JAVAC%"=="" set "JAVAC=javac"

if not exist "%ROOT%src\main\webapp\WEB-INF\lib\mysql-connector-j-8.0.33.jar" (
  echo Missing JDBC driver in src\main\webapp\WEB-INF\lib.
  exit /b 1
)
if not exist "%CATALINA_HOME%\lib\servlet-api.jar" (
  echo Apache Tomcat not found at "%CATALINA_HOME%". Set CATALINA_HOME to your Tomcat folder.
  exit /b 1
)

echo [1/4] Cleaning build folders...
if exist "%ROOT%build" rmdir /s /q "%ROOT%build"
if exist "%ROOT%dist\guard-roster" rmdir /s /q "%ROOT%dist\guard-roster"
mkdir "%ROOT%build\classes"
mkdir "%ROOT%dist\guard-roster"

echo [2/4] Compiling Java sources...
dir /s /b "%ROOT%src\main\java\*.java" > "%ROOT%build\sources.txt"
"%JAVAC%" -source 8 -target 8 -encoding UTF-8 -nowarn -cp "%CATALINA_HOME%\lib\servlet-api.jar;%ROOT%src\main\webapp\WEB-INF\lib\*" -d "%ROOT%build\classes" @"%ROOT%build\sources.txt"
if errorlevel 1 (
  echo Compilation failed.
  exit /b 1
)

echo [3/4] Assembling web application...
xcopy "%ROOT%src\main\webapp\*" "%ROOT%dist\guard-roster\" /E /I /Y /Q >nul
xcopy "%ROOT%build\classes\*" "%ROOT%dist\guard-roster\WEB-INF\classes\" /E /I /Y /Q >nul

echo [4/4] Deploying to %CATALINA_HOME%\webapps\guard-roster...
if exist "%CATALINA_HOME%\webapps\guard-roster" rmdir /s /q "%CATALINA_HOME%\webapps\guard-roster"
xcopy "%ROOT%dist\guard-roster\*" "%CATALINA_HOME%\webapps\guard-roster\" /E /I /Y /Q >nul

echo.
echo Build complete. Open http://localhost:8080/guard-roster/ after Tomcat is running.
echo Demo accounts: admin / Admin@123 and G-001 / Guard@123
exit /b 0
