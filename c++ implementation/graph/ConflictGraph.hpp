#pragma once
#include "../model/Course.hpp"
#include <vector>

namespace graph {

class ConflictGraph {
private:
    std::vector<model::Course> courses_;
    std::vector<std::vector<int>> adj_;
    int edgeCount_ = 0;
    double buildTimeMs_ = 0.0;

public:
    ConflictGraph() = default;
    explicit ConflictGraph(std::vector<model::Course> courses);

    int vertexCount() const;
    int edgeCount() const;
    double buildTimeMs() const;

    const std::vector<model::Course>& courses() const;
    const model::Course& course(int idx) const;
    const std::vector<int>& neighbors(int u) const;
    int degree(int u) const;
    bool hasEdge(int u, int v) const;
};

} // namespace graph
