#include "ConflictGraph.hpp"
#include <algorithm>
#include <chrono>
#include <unordered_map>

namespace graph {

ConflictGraph::ConflictGraph(std::vector<model::Course> courses) : courses_(std::move(courses)) {
    auto start = std::chrono::steady_clock::now();

    int n = static_cast<int>(courses_.size());
    adj_.assign(n, {});

    // Inverted index: studentId -> list of course indices
    std::unordered_map<std::string, std::vector<int>> studentToCourses;
    for (int c = 0; c < n; ++c) {
        for (const std::string& s : courses_[c].students) {
            studentToCourses[s].push_back(c);
        }
    }

    // Add undirected edges between every pair of courses shared by a student
    for (const auto& entry : studentToCourses) {
        const std::vector<int>& list = entry.second;
        for (size_t i = 0; i < list.size(); ++i) {
            for (size_t j = i + 1; j < list.size(); ++j) {
                int u = list[i];
                int v = list[j];
                adj_[u].push_back(v);
                adj_[v].push_back(u);
            }
        }
    }

    // Deduplicate adjacency lists and count unique undirected edges
    long long totalHalfEdges = 0;
    for (int u = 0; u < n; ++u) {
        std::sort(adj_[u].begin(), adj_[u].end());
        adj_[u].erase(std::unique(adj_[u].begin(), adj_[u].end()), adj_[u].end());
        totalHalfEdges += static_cast<long long>(adj_[u].size());
    }
    edgeCount_ = static_cast<int>(totalHalfEdges / 2);

    auto end = std::chrono::steady_clock::now();
    buildTimeMs_ = std::chrono::duration<double, std::milli>(end - start).count();
}

int ConflictGraph::vertexCount() const { return static_cast<int>(courses_.size()); }
int ConflictGraph::edgeCount() const { return edgeCount_; }
double ConflictGraph::buildTimeMs() const { return buildTimeMs_; }

const std::vector<model::Course>& ConflictGraph::courses() const { return courses_; }
const model::Course& ConflictGraph::course(int idx) const { return courses_[idx]; }
const std::vector<int>& ConflictGraph::neighbors(int u) const { return adj_[u]; }
int ConflictGraph::degree(int u) const { return static_cast<int>(adj_[u].size()); }

bool ConflictGraph::hasEdge(int u, int v) const {
    return std::binary_search(adj_[u].begin(), adj_[u].end(), v);
}

} // namespace graph
