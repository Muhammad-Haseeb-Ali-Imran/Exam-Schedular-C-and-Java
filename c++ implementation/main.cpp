#include "algorithm/DSaturScheduler.hpp"
#include "algorithm/RoomAllocator.hpp"
#include "algorithm/WelshPowellScheduler.hpp"
#include "graph/ConflictGraph.hpp"
#include "io/FileDataLoader.hpp"
#include "io/ScheduleExporter.hpp"
#include "model/Course.hpp"
#include "model/Room.hpp"
#include "testing/BenchmarkRunner.hpp"
#include "testing/RandomDataGenerator.hpp"
#include "testing/ScheduleChecker.hpp"

#include <algorithm>
#include <iomanip>
#include <iostream>
#include <string>
#include <vector>

static void runAndDisplay(const std::string& title,
                          const std::vector<model::Course>& courses,
                          const std::vector<model::Room>& rooms,
                          bool useDsatur = true,
                          bool exportCsv = false,
                          const std::string& outSchedulePath = "schedule.csv") {
    std::cout << "\n--- " << title << " ---\n";
    graph::ConflictGraph g(courses);
    std::cout << "Courses: " << g.vertexCount()
              << " | Conflict Edges: " << g.edgeCount()
              << " | Graph Build: " << std::fixed << std::setprecision(2) << g.buildTimeMs() << " ms\n";

    algorithm::ColoringResult coloring = useDsatur
        ? algorithm::DSaturScheduler::colorGraph(g)
        : algorithm::WelshPowellScheduler::colorGraph(g);

    std::vector<std::string> logs;
    auto schedule = algorithm::RoomAllocator::allocateRooms(g, coloring, rooms, logs);
    auto report = testing::ScheduleChecker::verify(g.courses(), schedule);

    std::cout << "Algorithm: " << coloring.algorithmName
              << " | Coloring Time: " << std::fixed << std::setprecision(2) << coloring.runtimeMs << " ms\n";
    std::cout << report.toSummary() << "\n";

    for (const std::string& msg : logs) {
        std::cout << "  " << msg << "\n";
    }
    for (size_t i = 0; i < std::min<size_t>(5, report.errors.size()); ++i) {
        std::cout << "  [Error] " << report.errors[i] << "\n";
    }

    if (exportCsv) {
        io::ScheduleExporter::writeCourseScheduleCSV(outSchedulePath, schedule);
        std::cout << "Saved " << outSchedulePath << "\n";
    }

    io::ScheduleExporter::printTimetable(schedule, 10);
}

int main(int argc, char** argv) {
    if (argc >= 2) {
        std::string cmd = argv[1];
        if (cmd == "sample") {
            auto ds = testing::RandomDataGenerator::generateSmallSample();
            runAndDisplay("Small Hand-Checkable Sample", ds.courses, ds.rooms, true, false);
            return 0;
        }
        if (cmd == "bench") {
            testing::BenchmarkRunner::runAll();
            return 0;
        }
        if (cmd == "gen" && argc >= 4) {
            int students = std::stoi(argv[2]);
            int courses = std::stoi(argv[3]);
            unsigned seed = (argc >= 5) ? static_cast<unsigned>(std::stoul(argv[4])) : 42u;
            auto ds = testing::RandomDataGenerator::generateRandom(students, courses, seed);
            if (testing::RandomDataGenerator::writeDatasetCSV(ds)) {
                std::cout << "Generated enrollments.csv and rooms.csv (" << students
                          << " students, " << ds.courses.size() << " courses)\n";
                return 0;
            }
            std::cerr << "Failed to write CSV files.\n";
            return 1;
        }
        if (cmd == "run" && argc >= 4) {
            std::vector<model::Course> courses;
            std::vector<model::Room> rooms;
            if (!io::FileDataLoader::loadEnrollments(argv[2], courses)) {
                std::cerr << "Cannot load enrollments from: " << argv[2] << "\n";
                return 1;
            }
            if (!io::FileDataLoader::loadRooms(argv[3], rooms)) {
                std::cerr << "Cannot load rooms from: " << argv[3] << "\n";
                return 1;
            }
            bool useDsatur = (argc < 5) || (std::string(argv[4]) != "wp");
            std::string outPath = (argc >= 6) ? argv[5] : "schedule.csv";
            runAndDisplay("C++ Backend Schedule Run", courses, rooms, useDsatur, true, outPath);
            return 0;
        }

        std::cout << "Usage:\n"
                  << "  " << argv[0] << " sample\n"
                  << "  " << argv[0] << " bench\n"
                  << "  " << argv[0] << " gen <students> <courses> [seed]\n"
                  << "  " << argv[0] << " run <enrollments.csv> <rooms.csv> [dsatur|wp] [out_schedule.csv]\n";
        return 1;
    }

    // Interactive CLI menu when run with no arguments
    while (true) {
        std::cout << "\n=== Clash-Free Exam Scheduler (C++ Backend CLI) ===\n"
                  << "1. Run Small Hand-Checkable Sample\n"
                  << "2. Run Benchmark (DSATUR vs Welsh-Powell: 100 -> 3000 students)\n"
                  << "3. Run on enrollments.csv & rooms.csv (DSATUR)\n"
                  << "4. Run on enrollments.csv & rooms.csv (Welsh-Powell)\n"
                  << "0. Exit\n"
                  << "Choice: ";

        int choice = -1;
        if (!(std::cin >> choice)) break;

        if (choice == 0) break;
        else if (choice == 1) {
            auto ds = testing::RandomDataGenerator::generateSmallSample();
            runAndDisplay("Small Hand-Checkable Sample", ds.courses, ds.rooms, true, false);
        } else if (choice == 2) {
            testing::BenchmarkRunner::runAll();
        } else if (choice == 3 || choice == 4) {
            std::vector<model::Course> courses;
            std::vector<model::Room> rooms;
            if (!io::FileDataLoader::loadEnrollments("enrollments.csv", courses)) {
                std::cout << "Could not open enrollments.csv in current directory.\n";
                continue;
            }
            if (!io::FileDataLoader::loadRooms("rooms.csv", rooms)) {
                rooms = io::FileDataLoader::getDefaultRooms();
            }
            runAndDisplay("CSV Schedule Run", courses, rooms, choice == 3, true);
        }
    }
    return 0;
}
