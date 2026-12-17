package scheduler.model;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Represents one scheduled exam: a Course assigned to a Timeslot and one or more Rooms
 * (when a large course is split across multiple rooms).
 */
public class ScheduledExam {
    public static class RoomAllocation {
        private final Room room;
        private final int allocatedStudents;

        public RoomAllocation(Room room, int allocatedStudents) {
            this.room = room;
            this.allocatedStudents = allocatedStudents;
        }

        public Room getRoom() {
            return room;
        }

        public int getAllocatedStudents() {
            return allocatedStudents;
        }

        @Override
        public String toString() {
            return room.getRoomName() + " (" + allocatedStudents + "/" + room.getCapacity() + ")";
        }
    }

    private final Course course;
    private final Timeslot timeslot;
    private final List<RoomAllocation> roomAllocations;

    public ScheduledExam(Course course, Timeslot timeslot, List<RoomAllocation> roomAllocations) {
        this.course = course;
        this.timeslot = timeslot;
        this.roomAllocations = List.copyOf(roomAllocations);
    }

    public Course getCourse() {
        return course;
    }

    public Timeslot getTimeslot() {
        return timeslot;
    }

    public List<RoomAllocation> getRoomAllocations() {
        return Collections.unmodifiableList(roomAllocations);
    }

    public boolean isSplitAcrossRooms() {
        return roomAllocations.size() > 1;
    }

    public int getTotalAssignedCapacity() {
        int total = 0;
        for (RoomAllocation alloc : roomAllocations) {
            total += alloc.getRoom().getCapacity();
        }
        return total;
    }

    public String getRoomsDisplay() {
        if (roomAllocations.isEmpty()) return "UNASSIGNED";
        if (roomAllocations.size() == 1) {
            return roomAllocations.get(0).getRoom().getRoomName();
        }
        return "[SPLIT] " + roomAllocations.stream()
                .map(RoomAllocation::toString)
                .collect(Collectors.joining(" + "));
    }

    public String getPrimaryRoomName() {
        return roomAllocations.isEmpty() ? "" : roomAllocations.get(0).getRoom().getRoomName();
    }

    @Override
    public String toString() {
        return String.format("%-10s | %3d students | %-26s | %s",
                course.getCourseCode(),
                course.getEnrolledStudentsCount(),
                timeslot.toString(),
                getRoomsDisplay());
    }
}
