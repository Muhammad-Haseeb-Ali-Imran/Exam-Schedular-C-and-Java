#pragma once
#include "ColoringResult.hpp"
#include "../graph/ConflictGraph.hpp"

namespace algorithm {

class WelshPowellScheduler {
public:
    static ColoringResult colorGraph(const graph::ConflictGraph& g);
};

} // namespace algorithm
