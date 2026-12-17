#include "ScheduleChecker.hpp"
#include <sstream>
#include <unordered_map>
#include <unordered_set>

namespace testing {

std::string CheckReport::toSummary() const {
    std::ostringstream oss;
    if (passed) {
        oss << "[CHECKER PASSED] 0 student clashes | 0 room conflicts | 100% seated | "
            << timeslotsUsed << " timeslots | " << splitCoursesCount << " split courses";
    } else {
        oss << "[CHECKER FAILED] Unscheduled: " << unscheduledCourses
            << " | Student Clashes: " << studentClashes
            << " | Room Conflicts: " << roomDoubleBookings
            << " | Unseated: " << unseatedStudents;
    }
    return oss.str();
}

CheckReport ScheduleChecker::verify(const std::vector<model::Course>& allCourses,
                                    const std::vector<model::ScheduledExam>& schedule) {
    CheckReport rep;
    std::unordered_set<int> scheduledIndices;
    std::unordered_map<int, std::unordered_map<std::string, std::string>> slotStudentMap;
    std::unordered_map<int, std::unordered_map<std::string, std::string>> slotRoomMap;
    std::unordered_set<int> distinctSlots;

    for (const auto& exam : schedule) {
        int cIdx = exam.courseIdx;
        int slotIdx = exam.timeslot.slotIndex;
        scheduledIndices.insert(cIdx);
        distinctSlots.insert(slotIdx);

        if (exam.isSplit()) rep.splitCoursesCount++;

        // 1. Seating capacity check
        int enrolled = allCourses[cIdx].studentCount();
        int assignedCap = exam.totalAssignedCapacity();
        if (assignedCap < enrolled) {
            rep.unseatedStudents += (enrolled - assignedCap);
            rep.errors.push_back("Course " + exam.courseCode + " needs " + std::to_string(enrolled) +
                                 " seats but only has " + std::to_string(assignedCap));
        }

        // 2. Room double-booking check
        auto& usedRooms = slotRoomMap[slotIdx];
        for (const auto& alloc : exam.allocations) {
            auto it = usedRooms.find(alloc.room.name);
            if (it != usedRooms.end()) {
                rep.roomDoubleBookings++;
                rep.errors.push_back("Room " + alloc.room.name + " double-booked in " +
                                     exam.timeslot.label() + " (" + it->second + " & " + exam.courseCode + ")");
            } else {
                usedRooms[alloc.room.name] = exam.courseCode;
            }
        }

        // 3. Student clash check
        auto& studentInSlot = slotStudentMap[slotIdx];
        for (const std::string& sid : allCourses[cIdx].students) {
            auto it = studentInSlot.find(sid);
            if (it != studentInSlot.end()) {
                rep.studentClashes++;
                if (rep.errors.size() < 20) {
                    rep.errors.push_back("Student " + sid + " clash in " + exam.timeslot.label() +
                                         " (" + it->second + " & " + exam.courseCode + ")");
                }
            } else {
                studentInSlot[sid] = exam.courseCode;
            }
        }
    }

    // 4. All courses scheduled check
    for (size_t i = 0; i < allCourses.size(); ++i) {
        if (!scheduledIndices.count(static_cast<int>(i))) {
            rep.unscheduledCourses++;
            rep.errors.push_back("Unscheduled course: " + allCourses[i].code);
        }
    }

    rep.timeslotsUsed = static_cast<int>(distinctSlots.size());
    rep.passed = (rep.unscheduledCourses == 0 &&
                  rep.studentClashes == 0 &&
                  rep.roomDoubleBookings == 0 &&
                  rep.unseatedStudents == 0);
    return rep;
}

} // namespace testing
