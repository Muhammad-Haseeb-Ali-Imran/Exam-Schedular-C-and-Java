package scheduler.testing;

import scheduler.model.Course;
import scheduler.model.Room;
import scheduler.model.ScheduledExam;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Independent Schedule Checker / Validator.
 *
 * Confirms:
 * 1. Every course is scheduled.
 * 2. ZERO student clashes (no student has two exams in the same timeslot).
 * 3. ZERO room double-bookings (no room is assigned to two courses in the same timeslot).
 * 4. Every student has a seat (total assigned capacity >= enrolled students for every course).
 *
 * Owner: Muhammad Haseeb Ali Imran (558412)
 */
public class ScheduleChecker {

    public static class CheckReport {
        private final boolean passed;
        private final int unscheduledCourses;
        private final int studentClashes;
        private final int roomDoubleBookings;
        private final int unseatedStudents;
        private final int splitCoursesCount;
        private final int timeslotsUsed;
        private final List<String> errors;

        public CheckReport(boolean passed, int unscheduledCourses, int studentClashes,
                           int roomDoubleBookings, int unseatedStudents,
                           int splitCoursesCount, int timeslotsUsed, List<String> errors) {
            this.passed = passed;
            this.unscheduledCourses = unscheduledCourses;
            this.studentClashes = studentClashes;
            this.roomDoubleBookings = roomDoubleBookings;
            this.unseatedStudents = unseatedStudents;
            this.splitCoursesCount = splitCoursesCount;
            this.timeslotsUsed = timeslotsUsed;
            this.errors = errors;
        }

        public boolean isPassed() { return passed; }
        public int getStudentClashes() { return studentClashes; }
        public int getRoomDoubleBookings() { return roomDoubleBookings; }
        public int getUnseatedStudents() { return unseatedStudents; }
        public int getSplitCoursesCount() { return splitCoursesCount; }
        public int getTimeslotsUsed() { return timeslotsUsed; }
        public List<String> getErrors() { return errors; }

        public String toSummary() {
            if (passed) {
                return String.format(
                    "[CHECKER PASSED] 0 student clashes | 0 room conflicts | 100%% students seated | %d timeslots | %d split courses",
                    timeslotsUsed, splitCoursesCount);
            }
            return String.format(
                "[CHECKER FAILED] Unscheduled: %d | Student Clashes: %d | Room Conflicts: %d | Unseated Students: %d",
                unscheduledCourses, studentClashes, roomDoubleBookings, unseatedStudents);
        }
    }

    public static CheckReport verify(List<Course> allCourses, List<ScheduledExam> schedule) {
        List<String> errors = new ArrayList<>();
        int studentClashes = 0;
        int roomDoubleBookings = 0;
        int unseatedStudents = 0;
        int splitCourses = 0;

        // Track scheduled courses
        Set<Course> scheduledCourses = new HashSet<>();
        // Track student -> slot -> course (to catch student clashes)
        Map<Integer, Map<String, Course>> slotStudentMap = new HashMap<>();
        // Track slot -> used rooms (to catch room double bookings)
        Map<Integer, Map<Room, Course>> slotRoomMap = new HashMap<>();
        Set<Integer> distinctSlots = new HashSet<>();

        for (ScheduledExam exam : schedule) {
            Course course = exam.getCourse();
            int slotIdx = exam.getTimeslot().getSlotIndex();
            scheduledCourses.add(course);
            distinctSlots.add(slotIdx);

            if (exam.isSplitAcrossRooms()) {
                splitCourses++;
            }

            // 1. Check seating capacity
            int enrolled = course.getEnrolledStudentsCount();
            int totalCap = exam.getTotalAssignedCapacity();
            if (totalCap < enrolled) {
                int missing = enrolled - totalCap;
                unseatedStudents += missing;
                errors.add("Course " + course.getCourseCode() + " needs " + enrolled
                        + " seats but only has " + totalCap + ".");
            }

            // 2. Check room double-booking in same slot
            Map<Room, Course> usedRooms = slotRoomMap.computeIfAbsent(slotIdx, k -> new HashMap<>());
            for (ScheduledExam.RoomAllocation alloc : exam.getRoomAllocations()) {
                Course prev = usedRooms.putIfAbsent(alloc.getRoom(), course);
                if (prev != null) {
                    roomDoubleBookings++;
                    errors.add("Room " + alloc.getRoom().getRoomName() + " double-booked in "
                            + exam.getTimeslot() + " (" + prev.getCourseCode() + " & " + course.getCourseCode() + ")");
                }
            }

            // 3. Check student clashes in same slot
            Map<String, Course> studentExamInSlot = slotStudentMap.computeIfAbsent(slotIdx, k -> new HashMap<>());
            for (String studentId : course.getEnrolledStudentsSet()) {
                Course prev = studentExamInSlot.putIfAbsent(studentId, course);
                if (prev != null) {
                    studentClashes++;
                    if (errors.size() < 15) {
                        errors.add("Student " + studentId + " has clash in " + exam.getTimeslot()
                                + ": " + prev.getCourseCode() + " & " + course.getCourseCode());
                    }
                }
            }
        }

        int unscheduled = 0;
        for (Course c : allCourses) {
            if (!scheduledCourses.contains(c)) {
                unscheduled++;
                errors.add("Course " + c.getCourseCode() + " was not scheduled!");
            }
        }

        boolean passed = (unscheduled == 0 && studentClashes == 0
                && roomDoubleBookings == 0 && unseatedStudents == 0);

        return new CheckReport(passed, unscheduled, studentClashes, roomDoubleBookings,
                unseatedStudents, splitCourses, distinctSlots.size(), errors);
    }
}
