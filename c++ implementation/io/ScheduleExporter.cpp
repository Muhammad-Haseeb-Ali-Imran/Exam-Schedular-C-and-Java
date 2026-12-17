#include "ScheduleExporter.hpp"
#include <algorithm>
#include <fstream>
#include <iomanip>
#include <iostream>
#include <map>
#include <unordered_map>

namespace io {

bool ScheduleExporter::writeCourseScheduleCSV(const std::string& path,
                                              const std::vector<model::ScheduledExam>& schedule) {
    std::ofstream fout(path);
    if (!fout.is_open()) return false;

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

bool ScheduleExporter::writeStudentScheduleCSV(const std::string& path,
                                               const std::vector<model::Course>& courses,
                                               const std::vector<model::ScheduledExam>& schedule) {
    std::ofstream fout(path);
    if (!fout.is_open()) return false;

    std::unordered_map<int, model::Timeslot> slotOfCourse;
    for (const auto& exam : schedule) {
        slotOfCourse[exam.courseIdx] = exam.timeslot;
    }

    struct Entry {
        int slotIdx;
        std::string courseCode;
        model::Timeslot ts;
    };
    std::map<std::string, std::vector<Entry>> studentExams;

    for (size_t c = 0; c < courses.size(); ++c) {
        auto it = slotOfCourse.find(static_cast<int>(c));
        if (it == slotOfCourse.end()) continue;
        for (const std::string& sid : courses[c].students) {
            studentExams[sid].push_back({it->second.slotIndex, courses[c].code, it->second});
        }
    }

    fout << "StudentID,Course,Day,Slot\n";
    for (auto& kv : studentExams) {
        std::sort(kv.second.begin(), kv.second.end(), [](const Entry& a, const Entry& b) {
            return a.slotIdx < b.slotIdx;
        });
        for (const auto& e : kv.second) {
            fout << kv.first << "," << e.courseCode << ","
                 << e.ts.day() << "," << e.ts.slotInDay() << "\n";
        }
    }
    return true;
}

void ScheduleExporter::printTimetable(const std::vector<model::ScheduledExam>& schedule, int maxSlotsToShow) {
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
