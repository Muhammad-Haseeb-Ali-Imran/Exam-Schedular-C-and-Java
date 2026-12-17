#pragma once
#include "../model/Course.hpp"
#include "../model/Room.hpp"
#include <string>
#include <vector>

namespace testing {

struct Dataset {
    std::vector<model::Course> courses;
    std::vector<model::Room> rooms;
    int studentCount = 0;
};

class RandomDataGenerator {
public:
    static Dataset generateSmallSample();
    static Dataset generateRandom(int numStudents, int numCourses, unsigned int seed = 42);
    static bool writeDatasetCSV(const Dataset& ds,
                                const std::string& enrollmentsPath = "enrollments.csv",
                                const std::string& roomsPath = "rooms.csv");
};

} // namespace testing
