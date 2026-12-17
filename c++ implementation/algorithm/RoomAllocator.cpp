#include "RoomAllocator.hpp"
#include <algorithm>
#include <map>

namespace algorithm {

namespace {

bool tryAllocateInSlot(int neededSeats,
                       const std::vector<model::Room>& allRooms,
                       std::vector<bool>& roomUsedInSlot,
                       std::vector<model::RoomAllocation>& outAllocations) {
    outAllocations.clear();
    int R = static_cast<int>(allRooms.size());

    // 1. Best-Fit: smallest free room with capacity >= neededSeats
    int bestRoom = -1;
    for (int r = 0; r < R; ++r) {
        if (!roomUsedInSlot[r] && allRooms[r].capacity >= neededSeats) {
            if (bestRoom == -1 || allRooms[r].capacity < allRooms[bestRoom].capacity) {
                bestRoom = r;
            }
        }
    }
    if (bestRoom != -1) {
        roomUsedInSlot[bestRoom] = true;
        outAllocations.push_back({allRooms[bestRoom], neededSeats});
        return true;
    }

    // 2. Multi-room split: sort free rooms descending by capacity
    std::vector<int> freeRooms;
    for (int r = 0; r < R; ++r) {
        if (!roomUsedInSlot[r]) freeRooms.push_back(r);
    }
    std::sort(freeRooms.begin(), freeRooms.end(), [&](int a, int b) {
        return allRooms[a].capacity > allRooms[b].capacity;
    });

    int remaining = neededSeats;
    std::vector<int> chosen;
    for (int r : freeRooms) {
        chosen.push_back(r);
        remaining -= allRooms[r].capacity;
        if (remaining <= 0) break;
    }
    if (remaining > 0) {
        return false; // Not enough free seats in this slot
    }

    remaining = neededSeats;
    for (int r : chosen) {
        int seats = std::min(remaining, allRooms[r].capacity);
        roomUsedInSlot[r] = true;
        outAllocations.push_back({allRooms[r], seats});
        remaining -= seats;
    }
    return true;
}

} // namespace

std::vector<model::ScheduledExam> RoomAllocator::allocateRooms(
    const graph::ConflictGraph& g,
    const ColoringResult& coloring,
    const std::vector<model::Room>& rooms,
    std::vector<std::string>& logs,
    int slotsPerDay) {

    std::vector<model::ScheduledExam> schedule;
    if (rooms.empty()) {
        logs.push_back("[ERROR] No rooms available for allocation!");
        return schedule;
    }

    int totalSeatsPerSlot = 0;
    for (const auto& r : rooms) totalSeatsPerSlot += r.capacity;

    int maxSlot = std::max(0, coloring.colorsUsed - 1);
    std::vector<std::vector<int>> slotGroups(maxSlot + 1);
    for (int c = 0; c < g.vertexCount(); ++c) {
        int s = coloring.colorOf[c];
        if (s >= 0 && s <= maxSlot) slotGroups[s].push_back(c);
    }

    std::map<int, std::vector<bool>> freeMaskBySlot;
    std::map<int, std::vector<int>> placedBySlot;
    auto getMask = [&](int slotIdx) -> std::vector<bool>& {
        auto it = freeMaskBySlot.find(slotIdx);
        if (it == freeMaskBySlot.end()) {
            it = freeMaskBySlot.emplace(slotIdx, std::vector<bool>(rooms.size(), false)).first;
        }
        return it->second;
    };

    std::vector<int> spilledCourses;

    // Pass 1: Allocate courses in their assigned color slots (largest courses first)
    for (int slotIdx = 0; slotIdx <= maxSlot; ++slotIdx) {
        std::vector<int> coursesInSlot = slotGroups[slotIdx];
        std::sort(coursesInSlot.begin(), coursesInSlot.end(), [&](int a, int b) {
            return g.course(a).studentCount() > g.course(b).studentCount();
        });

        std::vector<bool>& usedMask = getMask(slotIdx);
        for (int c : coursesInSlot) {
            int needed = g.course(c).studentCount();
            if (needed > totalSeatsPerSlot) {
                logs.push_back("[ERROR] Course " + g.course(c).code + " (" + std::to_string(needed) +
                               " students) exceeds total capacity of all rooms (" +
                               std::to_string(totalSeatsPerSlot) + ")!");
                continue;
            }

            std::vector<model::RoomAllocation> allocs;
            if (tryAllocateInSlot(needed, rooms, usedMask, allocs)) {
                model::ScheduledExam exam;
                exam.courseIdx = c;
                exam.courseCode = g.course(c).code;
                exam.studentCount = needed;
                exam.timeslot = model::Timeslot(slotIdx, slotsPerDay);
                exam.allocations = std::move(allocs);

                if (exam.isSplit()) {
                    logs.push_back("[ROOM SPLIT] " + exam.courseCode + " (" + std::to_string(needed) +
                                   " students) -> " + exam.roomsDisplay());
                }
                schedule.push_back(std::move(exam));
                placedBySlot[slotIdx].push_back(c);
            } else {
                spilledCourses.push_back(c);
            }
        }
    }

    // Pass 2: Spillover for courses that couldn't fit in their initial slot
    std::sort(spilledCourses.begin(), spilledCourses.end(), [&](int a, int b) {
        return g.course(a).studentCount() > g.course(b).studentCount();
    });

    int nextNewSlot = maxSlot + 1;
    for (int c : spilledCourses) {
        int needed = g.course(c).studentCount();
        bool placed = false;

        for (int slotIdx = 0; slotIdx <= nextNewSlot; ++slotIdx) {
            bool clash = false;
            for (int other : placedBySlot[slotIdx]) {
                if (g.hasEdge(c, other)) {
                    clash = true;
                    break;
                }
            }
            if (clash) continue;

            std::vector<bool>& usedMask = getMask(slotIdx);
            std::vector<model::RoomAllocation> allocs;
            if (tryAllocateInSlot(needed, rooms, usedMask, allocs)) {
                model::ScheduledExam exam;
                exam.courseIdx = c;
                exam.courseCode = g.course(c).code;
                exam.studentCount = needed;
                exam.timeslot = model::Timeslot(slotIdx, slotsPerDay);
                exam.allocations = std::move(allocs);

                logs.push_back("[SPILLOVER] " + exam.courseCode + " moved to " +
                               exam.timeslot.label() + " (" + exam.roomsDisplay() + ")");
                schedule.push_back(std::move(exam));
                placedBySlot[slotIdx].push_back(c);
                if (slotIdx == nextNewSlot) nextNewSlot++;
                placed = true;
                break;
            }
        }

        if (!placed) {
            logs.push_back("[ERROR] Could not place spilled course " + g.course(c).code);
        }
    }

    return schedule;
}

} // namespace algorithm
