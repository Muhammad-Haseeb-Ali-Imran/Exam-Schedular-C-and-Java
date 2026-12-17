@echo off
cd /d "%~dp0"
set "CXX=g++"
where g++ >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
  if exist "C:\raylib\w64devkit\bin\g++.exe" (
    set "CXX=C:\raylib\w64devkit\bin\g++.exe"
  ) else (
    echo [ERROR] g++ not found in PATH or C:\raylib\w64devkit\bin\g++.exe
    exit /b 1
  )
)
"%CXX%" -O2 -std=c++17 -Wall -Wextra ^
  main.cpp ^
  model\Course.cpp ^
  model\ScheduledExam.cpp ^
  graph\ConflictGraph.cpp ^
  algorithm\DSaturScheduler.cpp ^
  algorithm\WelshPowellScheduler.cpp ^
  algorithm\RoomAllocator.cpp ^
  io\FileDataLoader.cpp ^
  io\ScheduleExporter.cpp ^
  testing\RandomDataGenerator.cpp ^
  testing\ScheduleChecker.cpp ^
  testing\BenchmarkRunner.cpp ^
  -o exam_scheduler.exe
if %ERRORLEVEL% NEQ 0 exit /b %ERRORLEVEL%
exam_scheduler.exe %*
