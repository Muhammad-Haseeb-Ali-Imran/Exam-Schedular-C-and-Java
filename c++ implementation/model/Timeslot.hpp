#pragma once
#include <string>

namespace model {

struct Timeslot {
    int slotIndex = 0;
    int slotsPerDay = 3;

    Timeslot() = default;
    Timeslot(int idx, int spd = 3) : slotIndex(idx), slotsPerDay(spd) {}

    int day() const { return (slotIndex / slotsPerDay) + 1; }
    int slotInDay() const { return (slotIndex % slotsPerDay) + 1; }

    std::string dayLabel() const {
        return "Day " + std::to_string(day());
    }

    std::string timeLabel() const {
        int s = slotInDay();
        if (s == 1) return "9:00 AM";
        if (s == 2) return "12:30 PM";
        if (s == 3) return "4:00 PM";
        return "Slot " + std::to_string(s);
    }

    std::string label() const {
        return dayLabel() + " - Slot " + std::to_string(slotInDay());
    }
};

} // namespace model
