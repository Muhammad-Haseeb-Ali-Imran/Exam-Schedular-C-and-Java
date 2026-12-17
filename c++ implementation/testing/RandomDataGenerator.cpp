#include "RandomDataGenerator.hpp"
#include <algorithm>
#include <fstream>
#include <iomanip>
#include <random>
#include <sstream>
#include <unordered_set>

namespace testing {

Dataset RandomDataGenerator::generateSmallSample() {
    Dataset ds;
    ds.studentCount = 10;
    ds.rooms = {
        {"Room-A", 4},
        {"Room-B", 4},
        {"Lab-1", 3}
    };

    std::vector<std::pair<std::string, std::vector<std::string>>> raw = {
        {"CS101", {"S01", "S02", "S03", "S04", "S05", "S06"}}, // 6 students -> forces room split
        {"CS102", {"S01", "S02", "S07", "S08"}},
        {"MATH1", {"S03", "S04", "S09", "S10"}},
        {"PHYS1", {"S05", "S07", "S09"}},
        {"ENG10", {"S06", "S08", "S10"}},
        {"HIST1", {"S02", "S04", "S06"}}
    };

    for (const auto& item : raw) {
        model::Course c(item.first, item.first);
        for (const std::string& s : item.second) {
            c.addStudent(s);
        }
        ds.courses.push_back(std::move(c));
    }
    return ds;
}

Dataset RandomDataGenerator::generateRandom(int numStudents, int numCourses, unsigned int seed) {
    Dataset ds;
    ds.studentCount = numStudents;

    for (int i = 1; i <= numCourses; ++i) {
        std::ostringstream oss;
        oss << "C" << std::setfill('0') << std::setw(3) << i;
        ds.courses.emplace_back(oss.str(), oss.str());
    }

    std::mt19937 rng(seed);
    std::uniform_real_distribution<double> dist(0.0, 1.0);

    for (int s = 1; s <= numStudents; ++s) {
        std::ostringstream sid;
        sid << "S" << std::setfill('0') << std::setw(5) << s;

        int k = 4 + static_cast<int>(rng() % 3); // 4 to 6 courses per student
        std::unordered_set<int> chosen;
        int guard = 0;
        while (static_cast<int>(chosen.size()) < std::min(k, numCourses) && guard++ < 1000) {
            double u = dist(rng);
            int c = std::min(numCourses - 1, static_cast<int>(numCourses * u * u));
            chosen.insert(c);
        }
        for (int c : chosen) {
            ds.courses[c].addStudent(sid.str());
        }
    }

    ds.courses.erase(
        std::remove_if(ds.courses.begin(), ds.courses.end(),
                       [](const model::Course& c) { return c.studentCount() == 0; }),
        ds.courses.end());

    for (int i = 1; i <= std::max(3, numStudents / 300); ++i) ds.rooms.emplace_back("Hall-" + std::to_string(i), 200);
    for (int i = 1; i <= std::max(4, numStudents / 150); ++i) ds.rooms.emplace_back("Room-" + std::to_string(i), 100);
    for (int i = 1; i <= std::max(6, numStudents / 100); ++i) ds.rooms.emplace_back("Class-" + std::to_string(i), 60);
    for (int i = 1; i <= std::max(6, numStudents / 100); ++i) ds.rooms.emplace_back("Lab-" + std::to_string(i), 40);

    return ds;
}

bool RandomDataGenerator::writeDatasetCSV(const Dataset& ds,
                                          const std::string& enrollmentsPath,
                                          const std::string& roomsPath) {
    std::ofstream fe(enrollmentsPath);
    if (!fe.is_open()) return false;
    fe << "StudentID,CourseCode\n";
    for (const auto& c : ds.courses) {
        for (const std::string& s : c.students) {
            fe << s << "," << c.code << "\n";
        }
    }

    std::ofstream fr(roomsPath);
    if (!fr.is_open()) return false;
    fr << "RoomName,Capacity\n";
    for (const auto& r : ds.rooms) {
        fr << r.name << "," << r.capacity << "\n";
    }
    return true;
}

} // namespace testing
