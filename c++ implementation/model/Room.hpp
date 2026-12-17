#pragma once
#include <string>

namespace model {

struct Room {
    std::string name;
    int capacity = 0;

    Room() = default;
    Room(std::string n, int cap) : name(std::move(n)), capacity(cap) {}
};

} // namespace model
