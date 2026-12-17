#include "DSaturScheduler.hpp"
#include <algorithm>
#include <chrono>
#include <unordered_set>
#include <vector>

namespace algorithm {

ColoringResult DSaturScheduler::colorGraph(const graph::ConflictGraph& g) {
    auto start = std::chrono::steady_clock::now();
    int n = g.vertexCount();

    ColoringResult res;
    res.algorithmName = "DSATUR";
    res.colorOf.assign(n, -1);

    std::vector<std::unordered_set<int>> neighborColors(n);
    std::vector<bool> colored(n, false);
    int maxColor = -1;

    for (int step = 0; step < n; ++step) {
        // 1. Pick uncolored vertex with highest saturation degree
        //    Tie-break: highest graph degree, then lexicographically smallest code
        int best = -1;
        int bestSat = -1;
        int bestDeg = -1;

        for (int v = 0; v < n; ++v) {
            if (colored[v]) continue;
            int sat = static_cast<int>(neighborColors[v].size());
            int deg = g.degree(v);

            bool better = false;
            if (best == -1) better = true;
            else if (sat != bestSat) better = (sat > bestSat);
            else if (deg != bestDeg) better = (deg > bestDeg);
            else better = (g.course(v).code < g.course(best).code);

            if (better) {
                best = v;
                bestSat = sat;
                bestDeg = deg;
            }
        }

        // 2. Assign smallest non-negative color not used by neighbors
        int chosen = 0;
        while (neighborColors[best].count(chosen)) {
            chosen++;
        }

        res.colorOf[best] = chosen;
        colored[best] = true;
        maxColor = std::max(maxColor, chosen);

        // 3. Update saturation sets of uncolored neighbors
        for (int nb : g.neighbors(best)) {
            if (!colored[nb]) {
                neighborColors[nb].insert(chosen);
            }
        }
    }

    res.colorsUsed = maxColor + 1;
    auto end = std::chrono::steady_clock::now();
    res.runtimeMs = std::chrono::duration<double, std::milli>(end - start).count();
    return res;
}

} // namespace algorithm
