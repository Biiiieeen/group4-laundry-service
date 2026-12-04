@echo off
setlocal
cd /d "%~dp0"
if not defined JAVA_HOME if exist "%ProgramFiles%\Java\jdk-27\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Java\jdk-27"
set "LAUNDRY_MAVEN=mvn.cmd"
where mvn.cmd >nul 2>nul
if errorlevel 1 set "LAUNDRY_MAVEN=%ProgramFiles%\Apache NetBeans\java\maven\bin\mvn.cmd"
if not exist "target\classes\com\group4\laundry\Main.class" (
    call "%LAUNDRY_MAVEN%" -DskipTests package
    if errorlevel 1 (
        echo Build failed. Install Maven or open and build this project in NetBeans.
        pause
        exit /b 1
    )
)
set "LAUNDRY_JAVA=java"
if defined JAVA_HOME set "LAUNDRY_JAVA=%JAVA_HOME%\bin\java.exe"
set "LAUNDRY_DRIVER=%USERPROFILE%\.m2\repository\com\mysql\mysql-connector-j\9.5.0\mysql-connector-j-9.5.0.jar"
if exist "lib\mysql-connector-j-9.5.0.jar" set "LAUNDRY_DRIVER=lib\mysql-connector-j-9.5.0.jar"
"%LAUNDRY_JAVA%" -cp "target\classes;%LAUNDRY_DRIVER%" com.group4.laundry.Main
pause
