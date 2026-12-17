#pragma once
#include "Room.hpp"
#include "Timeslot.hpp"
#include <string>
#include <vector>

namespace model {

struct RoomAllocation {
    Room room;
    int assignedSeats = 0;
};

struct ScheduledExam {
    int courseIdx = -1;
    std::string courseCode;
    int studentCount = 0;
    Timeslot timeslot;
    std::vector<RoomAllocation> allocations;

    bool isSplit() const;
    int totalAssignedCapacity() const;
    std::string roomsDisplay() const;
};

} // namespace model
