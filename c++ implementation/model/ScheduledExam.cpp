#include "ScheduledExam.hpp"

namespace model {

bool ScheduledExam::isSplit() const {
    return allocations.size() > 1;
}

int ScheduledExam::totalAssignedCapacity() const {
    int sum = 0;
    for (const auto& a : allocations) {
        sum += a.room.capacity;
    }
    return sum;
}

std::string ScheduledExam::roomsDisplay() const {
    std::string out;
    for (size_t i = 0; i < allocations.size(); ++i) {
        if (i > 0) out += " + ";
        out += allocations[i].room.name + ":" + std::to_string(allocations[i].assignedSeats);
    }
    return out;
}

} // namespace model
