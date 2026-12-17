# Clash-Free Exam Scheduler

> **Data Structures & Algorithms (DSA) Semester Project — NUST**  
> A modular Java + JavaFX application that builds a course conflict graph, schedules exams without student clashes using **DSATUR** and **Welsh-Powell** graph coloring, allocates & splits rooms across large courses, and independently verifies every schedule.

---

## Features

- **Adjacency-List Conflict Graph (`ConflictGraph`)**: Built **once** from student enrollments using a `student -> courses` inverted index, then reused across algorithms.
- **Dual Graph Coloring Algorithms**:
  - **DSATUR (Degree of Saturation)**: Dynamically picks the uncolored course with the highest number of distinct neighbor colors, breaking ties by graph degree.
  - **Welsh-Powell**: Sorts courses statically by conflict degree descending and greedily assigns timeslots (used for comparison with DSATUR).
- **Best-Fit Room Allocation & Multi-Room Splitting (`RoomAllocator`)**:
  - Sorts courses in each timeslot largest-first.
  - Assigns the smallest room that fits (**Best-Fit**), or **splits** a large course across multiple rooms when no single room is large enough.
  - Automatically spills over to a clash-free slot if total room capacity in a slot is exhausted.
- **Independent Schedule Checker (`ScheduleChecker`)**:
  - Verifies **0 student clashes**, **0 room double-bookings**, and **100% of students seated**.
- **Random Data Generator & Scaling Benchmark (`RandomDataGenerator`, `BenchmarkRunner`)**:
  - Includes a small hand-checkable sample (10 students, 6 courses, 1 room split) and a random generator tested up to **3,000+ students**.
- **Excel & CSV File Support (`FileDataLoader`)**:
  - Reads `.xlsx` (via Apache POI `DataFormatter`) and `.csv` enrollment & room files.
- **Interactive JavaFX GUI (`LoginView`, `DashboardView`)**:
  - Animated particle login screen, Dark/Light mode toggle, live log console, 1-click benchmark, and color-coded timetable (split-room courses highlighted).

---

## Project Structure (Modular Architecture)

```text
exam-scheduler-java/
├── pom.xml                                        # Maven config (Java 21, JavaFX 21, Apache POI 5.3.0)
├── run.bat                                        # Windows 1-click launcher
├── sample_data/
│   ├── enrollments_sample.csv                     # Small hand-checkable student-course sample
│   └── rooms_sample.csv                           # Sample room capacities (triggers room split)
└── src/main/
    ├── resources/
    │   └── nust.jpg                               # Login screen logo
    └── java/scheduler/
        ├── MainApp.java                           # JavaFX entry point & scene navigation
        ├── model/
        │   ├── Course.java                        # Course + HashSet<String> of unique students
        │   ├── Room.java                          # Room name & seating capacity
        │   ├── Timeslot.java                      # Color index -> Day & Time mapping
        │   └── ScheduledExam.java                 # Course + Timeslot + List<RoomAllocation>
        ├── graph/
        │   └── ConflictGraph.java                 # Adjacency-list graph (built once & reused)
        ├── algorithm/
        │   ├── DSaturScheduler.java               # DSATUR graph coloring
        │   ├── WelshPowellScheduler.java          # Welsh-Powell graph coloring
        │   └── RoomAllocator.java                 # Best-fit & multi-room splitting
        ├── io/
        │   └── FileDataLoader.java                # .xlsx (Apache POI) & .csv loader
        ├── testing/
        │   ├── RandomDataGenerator.java           # Small sample + random generator (up to 3000+ students)
        │   ├── ScheduleChecker.java               # Independent clash & capacity verifier
        │   └── BenchmarkRunner.java               # CLI DSATUR vs Welsh-Powell benchmark
        └── ui/
            ├── LoginView.java                     # Animated login screen & About dialog
            └── DashboardView.java                 # Main dashboard, controls & timetable
```

---

## Benchmark Results (DSATUR vs Welsh-Powell)

| Students | Courses | Clash Edges | Graph Build | DSATUR | Welsh-Powell | Split Courses | Checker |
| :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| 100 | 20 | 159 | 1.20 ms | 12 slots / 0.49 ms | 12 slots / 1.09 ms | 0 | PASS |
| 500 | 40 | 641 | 2.16 ms | **19 slots** / 1.07 ms | 20 slots / 1.05 ms | 8 | PASS |
| 1000 | 60 | 1384 | 3.47 ms | **25 slots** / 1.78 ms | 28 slots / 0.89 ms | 12 | PASS |
| 3000 | 80 | 2826 | 9.87 ms | 42 slots / 2.71 ms | 42 slots / 1.47 ms | 16 | PASS |

---

## Prerequisites & How to Run

- **Java**: JDK 21+
- **Build Tool**: Apache Maven 3.9+

### 1. Run the JavaFX GUI
```bash
mvn clean javafx:run
```
Or on Windows, double-click `run.bat`.  
**Default Login Password:** `admin123`

### 2. Run the CLI Benchmark (100 → 3,000 Students)
```bash
mvn compile
java -cp target/classes scheduler.testing.BenchmarkRunner
```

### 3. Input File Format (`.xlsx` or `.csv`)
- **Enrollments**: Column 1 = `StudentID`, Column 2 = `CourseCode` (row 1 header is skipped).
- **Rooms** (optional): Column 1 = `RoomName`, Column 2 = `Capacity`.

---

## Group Members

| Name | Registration No. | Responsibilities |
| :--- | :---: | :--- |
| **Muhammad Haseeb Ali Imran** | `558412` | Welsh-Powell, Schedule Checker, Room Splitting |
| **Muhammad Bin Shahzad** | `542809` | DSATUR, File Input, Conflict Graph Building |

### Acknowledgments
- Inspired by Wikipedia's **DSatur** article and the **GCol** exam timetabling case study.
- Special thanks to **Sir Jaudat** for his guidance and mentorship throughout this project.
