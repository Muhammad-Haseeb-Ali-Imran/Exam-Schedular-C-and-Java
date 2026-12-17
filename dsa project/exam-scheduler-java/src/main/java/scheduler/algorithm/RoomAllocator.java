package scheduler.algorithm;

import scheduler.graph.ConflictGraph;
import scheduler.model.Course;
import scheduler.model.Room;
import scheduler.model.ScheduledExam;
import scheduler.model.Timeslot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Room Allocator with Sorting (Largest Courses First) & Multi-Room Splitting.
 *
 * For each timeslot produced by graph coloring:
 * 1. Sorts courses in the slot descending by enrolled student count (biggest first).
 * 2. Tries Best-Fit single-room assignment (smallest available room that fits the course).
 * 3. If no single room is large enough, SPLITS the course across multiple largest available rooms
 *    until every student has a seat.
 * 4. If a timeslot runs out of total room seats, safely spills the unseated course to a new
 *    clash-free timeslot so 100% of students are guaranteed seats.
 *
 * Owner: Muhammad Haseeb Ali Imran (558412)
 */
public class RoomAllocator {

    public static List<ScheduledExam> allocateRooms(
            ConflictGraph graph,
            Map<Course, Integer> colorAssignment,
            List<Room> rooms,
            Consumer<String> log) {

        List<ScheduledExam> schedule = new ArrayList<>();
        if (rooms.isEmpty()) {
            log.accept("[ERROR] No rooms available for allocation!");
            return schedule;
        }

        int totalRoomSeatsPerSlot = rooms.stream().mapToInt(Room::getCapacity).sum();

        // Group courses by initial color (timeslot index)
        Map<Integer, List<Course>> slotGroups = new HashMap<>();
        int maxSlot = -1;
        for (Map.Entry<Course, Integer> entry : colorAssignment.entrySet()) {
            slotGroups.computeIfAbsent(entry.getValue(), k -> new ArrayList<>()).add(entry.getKey());
            if (entry.getValue() > maxSlot) {
                maxSlot = entry.getValue();
            }
        }

        // Track remaining free rooms per slot and courses already placed in each slot
        Map<Integer, List<Room>> freeRoomsBySlot = new HashMap<>();
        Map<Integer, List<Course>> placedCoursesBySlot = new HashMap<>();

        List<Course> spilledCourses = new ArrayList<>();

        for (int slotIdx = 0; slotIdx <= maxSlot; slotIdx++) {
            List<Course> coursesInSlot = slotGroups.getOrDefault(slotIdx, List.of());
            if (coursesInSlot.isEmpty()) continue;

            // Sort biggest courses first
            List<Course> sortedCourses = new ArrayList<>(coursesInSlot);
            sortedCourses.sort(Comparator.comparingInt(Course::getEnrolledStudentsCount).reversed());

            List<Room> availableRooms = freeRoomsBySlot.computeIfAbsent(slotIdx, k -> new ArrayList<>(rooms));
            List<Course> placedInSlot = placedCoursesBySlot.computeIfAbsent(slotIdx, k -> new ArrayList<>());

            for (Course course : sortedCourses) {
                int needed = course.getEnrolledStudentsCount();
                if (needed > totalRoomSeatsPerSlot) {
                    log.accept("[ERROR] Course " + course.getCourseCode() + " (" + needed
                            + " students) exceeds total seats of ALL rooms combined (" + totalRoomSeatsPerSlot + ")!");
                    continue;
                }

                List<ScheduledExam.RoomAllocation> allocations = tryAllocateInSlot(course, availableRooms);
                if (allocations != null) {
                    ScheduledExam exam = new ScheduledExam(course, Timeslot.fromIndex(slotIdx), allocations);
                    schedule.add(exam);
                    placedInSlot.add(course);
                    if (exam.isSplitAcrossRooms()) {
                        log.accept("[ROOM SPLIT] " + course.getCourseCode() + " (" + needed
                                + " students) split across: " + exam.getRoomsDisplay());
                    }
                } else {
                    spilledCourses.add(course);
                }
            }
        }

        // Place any spilled courses into the earliest clash-free slot with enough seats
        int nextNewSlot = maxSlot + 1;
        spilledCourses.sort(Comparator.comparingInt(Course::getEnrolledStudentsCount).reversed());

        for (Course course : spilledCourses) {
            boolean placed = false;
            for (int slotIdx = 0; slotIdx <= nextNewSlot; slotIdx++) {
                List<Course> placedInSlot = placedCoursesBySlot.computeIfAbsent(slotIdx, k -> new ArrayList<>());

                boolean hasClash = false;
                for (Course other : placedInSlot) {
                    if (graph.getNeighbors(course).contains(other)) {
                        hasClash = true;
                        break;
                    }
                }
                if (hasClash) continue;

                List<Room> availableRooms = freeRoomsBySlot.computeIfAbsent(slotIdx, k -> new ArrayList<>(rooms));
                List<ScheduledExam.RoomAllocation> allocations = tryAllocateInSlot(course, availableRooms);
                if (allocations != null) {
                    ScheduledExam exam = new ScheduledExam(course, Timeslot.fromIndex(slotIdx), allocations);
                    schedule.add(exam);
                    placedInSlot.add(course);
                    if (slotIdx == nextNewSlot) nextNewSlot++;
                    log.accept("[SPILLOVER] " + course.getCourseCode() + " moved to "
                            + exam.getTimeslot() + " (" + exam.getRoomsDisplay() + ") due to room capacity.");
                    placed = true;
                    break;
                }
            }
            if (!placed) {
                log.accept("[ERROR] Could not seat course " + course.getCourseCode());
            }
        }

        // Sort final schedule by timeslot index, then course size descending
        schedule.sort(Comparator
                .comparingInt((ScheduledExam e) -> e.getTimeslot().getSlotIndex())
                .thenComparing(Comparator.comparingInt((ScheduledExam e) -> e.getCourse().getEnrolledStudentsCount()).reversed()));

        return schedule;
    }

    /**
     * Tries Best-Fit single room first; if none fits, greedily splits across largest available rooms.
     */
    private static List<ScheduledExam.RoomAllocation> tryAllocateInSlot(Course course, List<Room> availableRooms) {
        int needed = course.getEnrolledStudentsCount();
        int totalAvail = availableRooms.stream().mapToInt(Room::getCapacity).sum();
        if (totalAvail < needed) {
            return null;
        }

        // 1. Best-Fit single room: smallest room with capacity >= needed
        Room bestSingle = null;
        for (Room r : availableRooms) {
            if (r.getCapacity() >= needed) {
                if (bestSingle == null || r.getCapacity() < bestSingle.getCapacity()) {
                    bestSingle = r;
                }
            }
        }

        if (bestSingle != null) {
            availableRooms.remove(bestSingle);
            return List.of(new ScheduledExam.RoomAllocation(bestSingle, needed));
        }

        // 2. Room Splitting: sort available rooms descending by capacity and take rooms until seated
        availableRooms.sort(Comparator.comparingInt(Room::getCapacity).reversed());
        List<ScheduledExam.RoomAllocation> allocations = new ArrayList<>();
        List<Room> usedRooms = new ArrayList<>();
        int remaining = needed;

        for (Room r : availableRooms) {
            if (remaining <= 0) break;
            int assigned = Math.min(remaining, r.getCapacity());
            allocations.add(new ScheduledExam.RoomAllocation(r, assigned));
            usedRooms.add(r);
            remaining -= assigned;
        }

        if (remaining > 0) {
            return null;
        }

        availableRooms.removeAll(usedRooms);
        return allocations;
    }
}
