#include "WelshPowellScheduler.hpp"
#include <algorithm>
#include <chrono>
#include <numeric>
#include <vector>

namespace algorithm {

ColoringResult WelshPowellScheduler::colorGraph(const graph::ConflictGraph& g) {
    auto start = std::chrono::steady_clock::now();
    int n = g.vertexCount();

    ColoringResult res;
    res.algorithmName = "Welsh-Powell";
    res.colorOf.assign(n, -1);

    // Sort courses descending by degree, tie-break by code ascending
    std::vector<int> order(n);
    std::iota(order.begin(), order.end(), 0);
    std::sort(order.begin(), order.end(), [&](int a, int b) {
        if (g.degree(a) != g.degree(b)) return g.degree(a) > g.degree(b);
        return g.course(a).code < g.course(b).code;
    });

    int coloredCount = 0;
    int currentColor = 0;

    while (coloredCount < n) {
        std::vector<int> inCurrentSlot;
        for (int u : order) {
            if (res.colorOf[u] != -1) continue;

            bool clashes = false;
            for (int placed : inCurrentSlot) {
                if (g.hasEdge(u, placed)) {
                    clashes = true;
                    break;
                }
            }

            if (!clashes) {
                res.colorOf[u] = currentColor;
                inCurrentSlot.push_back(u);
                coloredCount++;
            }
        }
        currentColor++;
    }

    res.colorsUsed = currentColor;
    auto end = std::chrono::steady_clock::now();
    res.runtimeMs = std::chrono::duration<double, std::milli>(end - start).count();
    return res;
}

} // namespace algorithm
