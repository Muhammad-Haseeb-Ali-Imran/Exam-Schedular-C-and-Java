#pragma once
#include "../model/Course.hpp"
#include "../model/Room.hpp"
#include <string>
#include <vector>

namespace io {

class FileDataLoader {
public:
    static std::vector<model::Room> getDefaultRooms();
    static bool loadEnrollments(const std::string& path, std::vector<model::Course>& outCourses);
    static bool loadRooms(const std::string& path, std::vector<model::Room>& outRooms);
};

} // namespace io
