#pragma once
#include "ColoringResult.hpp"
#include "../graph/ConflictGraph.hpp"
#include "../model/Room.hpp"
#include "../model/ScheduledExam.hpp"
#include <string>
#include <vector>

namespace algorithm {

class RoomAllocator {
public:
    static std::vector<model::ScheduledExam> allocateRooms(
        const graph::ConflictGraph& g,
        const ColoringResult& coloring,
        const std::vector<model::Room>& rooms,
        std::vector<std::string>& logs,
        int slotsPerDay = 3);
};

} // namespace algorithm
