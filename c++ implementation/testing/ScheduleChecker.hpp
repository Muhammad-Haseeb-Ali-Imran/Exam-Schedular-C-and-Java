#pragma once
#include "../model/Course.hpp"
#include "../model/ScheduledExam.hpp"
#include <string>
#include <vector>

namespace testing {

struct CheckReport {
    bool passed = false;
    int unscheduledCourses = 0;
    int studentClashes = 0;
    int roomDoubleBookings = 0;
    int unseatedStudents = 0;
    int splitCoursesCount = 0;
    int timeslotsUsed = 0;
    std::vector<std::string> errors;

    std::string toSummary() const;
};

class ScheduleChecker {
public:
    static CheckReport verify(const std::vector<model::Course>& allCourses,
                              const std::vector<model::ScheduledExam>& schedule);
};

} // namespace testing
