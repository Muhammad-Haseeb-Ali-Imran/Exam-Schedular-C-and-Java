# Clash-Free Exam Scheduler (C++ Backend + JavaFX Frontend)

A modular Data Structures & Algorithms (DSA) project that schedules university exams without student clashes using **DSATUR** and **Welsh-Powell** graph coloring, allocates and splits rooms across large courses, and independently verifies every schedule.

## Architecture

- **C++17 Backend (`c++ implementation/`)** — Core DSA engine:
  - `model/`: `Course`, `Room`, `Timeslot`, `ScheduledExam`
  - `graph/`: `ConflictGraph` (adjacency list built once via inverted `student -> courses` index)
  - `algorithm/`: `DSaturScheduler`, `WelshPowellScheduler`, `RoomAllocator` (Best-Fit + Multi-Room Splitting + Spillover)
  - `io/`: `FileDataLoader`, `ScheduleExporter`
  - `testing/`: `RandomDataGenerator`, `ScheduleChecker`, `BenchmarkRunner`
- **JavaFX Frontend (`dsa project/exam-scheduler-java/`)** — Interactive GUI:
  - `LoginView` & `DashboardView` connected to the C++ backend via `CppBackendBridge.java` (`ProcessBuilder` + CSV/stdout).

## How to Run

### 1. Build the C++ Backend
```powershell
cd "c++ implementation"
.\run.bat bench
```
This compiles `exam_scheduler.exe` and runs the DSATUR vs Welsh-Powell benchmark.

### 2. Launch the JavaFX Frontend
```powershell
cd "dsa project\exam-scheduler-java"
.\run.bat
```
Default login password: `admin123`.

## Contributors
- **Muhammad Haseeb Ali Imran** (`Muhammad-Haseeb-Ali-Imran`)
- **Muhammad Bin Shahzad** (`mhmd-bn-shzd`)

