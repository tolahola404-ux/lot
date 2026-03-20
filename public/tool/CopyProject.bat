@echo off
title Copy Project to Clipboard
color 0A

echo.
echo  ============================================
echo   Copy Project to Clipboard
echo   Reads project, saves to project_content.txt
echo   and copies to clipboard
echo  ============================================
echo.

set SCRIPT_DIR=%~dp0
if "%SCRIPT_DIR:~-1%"=="\" set SCRIPT_DIR=%SCRIPT_DIR:~0,-1%

echo  Compiling...
javac %SCRIPT_DIR%\CopyProject.java -d %SCRIPT_DIR%

if errorlevel 1 (
    echo.
    echo  ERROR: Compilation failed.
    pause
    exit /b 1
)

echo  Compiled OK.
echo.

if "%~1"=="" (
    echo  Reading current directory: %CD%
    echo.
    java -cp %SCRIPT_DIR% CopyProject .
) else (
    echo  Reading project: %~1
    echo.
    java -cp %SCRIPT_DIR% CopyProject %~1
)
