#include "FileDataLoader.hpp"
#include <cctype>
#include <fstream>
#include <sstream>
#include <unordered_map>

namespace io {

namespace {

std::string trim(const std::string& s) {
    size_t a = s.find_first_not_of(" \t\r\n");
    if (a == std::string::npos) return "";
    size_t b = s.find_last_not_of(" \t\r\n");
    return s.substr(a, b - a + 1);
}

std::string toLower(std::string s) {
    for (char& ch : s) ch = static_cast<char>(std::tolower(static_cast<unsigned char>(ch)));
    return s;
}

std::vector<std::string> splitCSV(const std::string& line) {
    std::vector<std::string> parts;
    std::stringstream ss(line);
    std::string item;
    while (std::getline(ss, item, ',')) {
        parts.push_back(trim(item));
    }
    return parts;
}

} // namespace

std::vector<model::Room> FileDataLoader::getDefaultRooms() {
    return {
        {"Hall-A", 200},
        {"Hall-B", 150},
        {"Room-101", 80},
        {"Room-102", 60},
        {"Lab-1", 40},
        {"Lab-2", 40}
    };
}

bool FileDataLoader::loadEnrollments(const std::string& path, std::vector<model::Course>& outCourses) {
    std::ifstream fin(path);
    if (!fin.is_open()) return false;

    outCourses.clear();
    std::unordered_map<std::string, int> courseIndex;
    std::string line;
    bool firstLine = true;

    while (std::getline(fin, line)) {
        line = trim(line);
        if (line.empty()) continue;

        std::vector<std::string> parts = splitCSV(line);
        if (parts.size() < 2) continue;

        if (firstLine) {
            firstLine = false;
            if (toLower(parts[0]).find("student") != std::string::npos) continue; // skip header
        }

        const std::string& studentId = parts[0];
        const std::string& courseCode = parts[1];
        if (studentId.empty() || courseCode.empty()) continue;

        auto it = courseIndex.find(courseCode);
        if (it == courseIndex.end()) {
            int idx = static_cast<int>(outCourses.size());
            courseIndex[courseCode] = idx;
            outCourses.emplace_back(courseCode, courseCode);
            outCourses[idx].addStudent(studentId);
        } else {
            outCourses[it->second].addStudent(studentId);
        }
    }
    return !outCourses.empty();
}

bool FileDataLoader::loadRooms(const std::string& path, std::vector<model::Room>& outRooms) {
    std::ifstream fin(path);
    if (!fin.is_open()) return false;

    outRooms.clear();
    std::string line;
    while (std::getline(fin, line)) {
        line = trim(line);
        if (line.empty()) continue;

        std::vector<std::string> parts = splitCSV(line);
        if (parts.size() < 2) continue;

        try {
            int cap = std::stoi(parts[1]);
            if (cap > 0) outRooms.emplace_back(parts[0], cap);
        } catch (...) {
            // Header or non-numeric line; skip safely
        }
    }
    return !outRooms.empty();
}

} // namespace io
