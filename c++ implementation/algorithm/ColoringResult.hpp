#pragma once
#include <string>
#include <vector>

namespace algorithm {

struct ColoringResult {
    std::string algorithmName;
    std::vector<int> colorOf; // colorOf[courseIdx] = slotIndex
    int colorsUsed = 0;
    double runtimeMs = 0.0;
};

} // namespace algorithm
