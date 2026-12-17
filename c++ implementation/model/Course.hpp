#pragma once
#include <string>
#include <unordered_set>
#include <vector>

namespace model {

struct Course {
    std::string code;
    std::string name;
    std::vector<std::string> students;
    std::unordered_set<std::string> studentSet;

    Course() = default;
    explicit Course(std::string c, std::string n = "");

    void addStudent(const std::string& studentId);
    int studentCount() const;
};

} // namespace model
