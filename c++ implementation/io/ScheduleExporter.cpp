#include "ScheduleExporter.hpp"
#include <algorithm>
#include <fstream>
#include <iomanip>
#include <iostream>
#include <map>
#include <unordered_map>

namespace io {

// Writes the course-level timetable to a CSV file sorted by timeslot, then course code.
bool ScheduleExporter::writeCourseScheduleCSV(const std::string& path,
                                              const std::vector<model::ScheduledExam>& schedule) {
    std::ofstream fout(path);
    if (!fout.is_open()) return false;

    // Copy so the original schedule vector isn't modified
    std::vector<model::ScheduledExam> sorted = schedule;
    std::sort(sorted.begin(), sorted.end(), [](const model::ScheduledExam& a, const model::ScheduledExam& b) {
        if (a.timeslot.slotIndex != b.timeslot.slotIndex)
            return a.timeslot.slotIndex < b.timeslot.slotIndex;
        return a.courseCode < b.courseCode;
    });

    fout << "Course,Students,Day,Slot,Rooms\n";
    for (const auto& exam : sorted) {
        fout << exam.courseCode << "," << exam.studentCount << ","
             << exam.timeslot.day() << "," << exam.timeslot.slotInDay() << ","
             << exam.roomsDisplay() << "\n";
    }
    return true;
}

// Prints a formatted timetable to stdout, capped at maxSlotsToShow timeslots.
void ScheduleExporter::printTimetable(const std::vector<model::ScheduledExam>& schedule, int maxSlotsToShow) {
    // Group pointers by slotIndex (sorted) to avoid copying ScheduledExam objects
    std::map<int, std::vector<const model::ScheduledExam*>> bySlot;
    for (const auto& exam : schedule) {
        bySlot[exam.timeslot.slotIndex].push_back(&exam);
    }

    int shown = 0;
    for (const auto& kv : bySlot) {
        if (shown >= maxSlotsToShow) {
            std::cout << "\n... (" << (bySlot.size() - shown)
                      << " more slots; full timetable saved to schedule.csv)\n";
            break;
        }
        shown++;
        std::cout << "\n" << kv.second.front()->timeslot.label()
                  << " (" << kv.second.size() << " exams)\n";
        for (const auto* ex : kv.second) {
            std::cout << "  " << std::left << std::setw(10) << ex->courseCode
                      << std::setw(6) << ex->studentCount
                      << ex->roomsDisplay() << "\n";
        }
    }
}

} // namespace io
