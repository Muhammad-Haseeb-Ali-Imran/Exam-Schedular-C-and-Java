#include "BenchmarkRunner.hpp"
#include "RandomDataGenerator.hpp"
#include "ScheduleChecker.hpp"
#include "../algorithm/DSaturScheduler.hpp"
#include "../algorithm/RoomAllocator.hpp"
#include "../algorithm/WelshPowellScheduler.hpp"
#include "../graph/ConflictGraph.hpp"
#include <iomanip>
#include <iostream>
#include <sstream>
#include <utility>
#include <vector>

namespace testing {

void BenchmarkRunner::runAll() {
    std::vector<std::pair<int, int>> configs = {
        {100, 20},
        {500, 40},
        {1000, 60},
        {3000, 80}
    };

    std::cout << "\n==================== DSATUR vs WELSH-POWELL BENCHMARK ====================\n";
    std::cout << std::left << std::setw(9) << "Students" << " | "
              << std::setw(7) << "Courses" << " | "
              << std::setw(6) << "Edges" << " | "
              << std::setw(9) << "Graph(ms)" << " | "
              << std::setw(16) << "DSATUR(sl/ms)" << " | "
              << std::setw(16) << "WP(sl/ms)" << " | "
              << std::setw(6) << "Splits" << " | "
              << "Check\n";
    std::cout << std::string(90, '-') << "\n";

    for (size_t i = 0; i < configs.size(); ++i) {
        int students = configs[i].first;
        int courses = configs[i].second;
        Dataset ds = RandomDataGenerator::generateRandom(students, courses, 42u + static_cast<unsigned>(i));

        // Build graph ONCE and reuse
        graph::ConflictGraph g(ds.courses);

        std::vector<std::string> logs;
        auto dsColor = algorithm::DSaturScheduler::colorGraph(g);
        auto dsSched = algorithm::RoomAllocator::allocateRooms(g, dsColor, ds.rooms, logs);
        auto dsCheck = ScheduleChecker::verify(g.courses(), dsSched);

        logs.clear();
        auto wpColor = algorithm::WelshPowellScheduler::colorGraph(g);
        auto wpSched = algorithm::RoomAllocator::allocateRooms(g, wpColor, ds.rooms, logs);
        auto wpCheck = ScheduleChecker::verify(g.courses(), wpSched);

        std::ostringstream dsStr, wpStr;
        dsStr << std::setw(2) << dsCheck.timeslotsUsed << " sl / "
              << std::fixed << std::setprecision(2) << dsColor.runtimeMs << "ms";
        wpStr << std::setw(2) << wpCheck.timeslotsUsed << " sl / "
              << std::fixed << std::setprecision(2) << wpColor.runtimeMs << "ms";

        std::cout << std::left << std::setw(9) << students << " | "
                  << std::setw(7) << g.vertexCount() << " | "
                  << std::setw(6) << g.edgeCount() << " | "
                  << std::right << std::setw(9) << std::fixed << std::setprecision(2) << g.buildTimeMs() << " | "
                  << std::left << std::setw(16) << dsStr.str() << " | "
                  << std::left << std::setw(16) << wpStr.str() << " | "
                  << std::setw(6) << dsCheck.splitCoursesCount << " | "
                  << ((dsCheck.passed && wpCheck.passed) ? "PASS" : "FAIL") << "\n";
    }
    std::cout << "==========================================================================\n";
}

} // namespace testing
