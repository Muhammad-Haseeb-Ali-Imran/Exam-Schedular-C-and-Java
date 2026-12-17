#pragma once
#include "../model/Course.hpp"
#include "../model/ScheduledExam.hpp"
#include <string>
#include <vector>

namespace io {

class ScheduleExporter {
public:
    static bool writeCourseScheduleCSV(const std::string& path,
                                       const std::vector<model::ScheduledExam>& schedule);

    static bool writeStudentScheduleCSV(const std::string& path,
                                        const std::vector<model::Course>& courses,
                                        const std::vector<model::ScheduledExam>& schedule);

    static void printTimetable(const std::vector<model::ScheduledExam>& schedule,
                               int maxSlotsToShow = 12);
};

} // namespace io
