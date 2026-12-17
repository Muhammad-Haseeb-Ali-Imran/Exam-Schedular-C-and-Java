#include "Course.hpp"

namespace model {

Course::Course(std::string c, std::string n) : code(std::move(c)), name(std::move(n)) {
    if (name.empty()) {
        name = code;
    }
}

void Course::addStudent(const std::string& studentId) {
    if (studentSet.insert(studentId).second) {
        students.push_back(studentId);
    }
}

int Course::studentCount() const {
    return static_cast<int>(students.size());
}

} // namespace model
