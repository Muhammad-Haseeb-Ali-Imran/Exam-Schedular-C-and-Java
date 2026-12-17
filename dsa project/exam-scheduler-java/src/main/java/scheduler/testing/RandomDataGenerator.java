package scheduler.testing;

import scheduler.model.Course;
import scheduler.model.Room;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Generates:
 * 1. A small hand-checkable dataset (6 courses, 10 students) with a deliberate room split
 *    so the schedule can be verified by hand during the demo/viva.
 * 2. Random datasets of any size (e.g., 100, 500, 1000, 3000 students) for stress testing
 *    and comparing DSATUR vs Welsh-Powell.
 */
public class RandomDataGenerator {

    public static class GeneratedDataset {
        private final String name;
        private final int studentCount;
        private final List<Course> courses;
        private final List<Room> rooms;

        public GeneratedDataset(String name, int studentCount, List<Course> courses, List<Room> rooms) {
            this.name = name;
            this.studentCount = studentCount;
            this.courses = courses;
            this.rooms = rooms;
        }

        public String getName() { return name; }
        public int getStudentCount() { return studentCount; }
        public List<Course> getCourses() { return courses; }
        public List<Room> getRooms() { return rooms; }
    }

    /**
     * Small hand-checkable sample:
     * - 10 students (S01..S10), 6 courses (CS101, CS102, MATH201, PHY101, ENG101, DSA200)
     * - DSA200 has 7 students while largest single room holds 5 -> demonstrates ROOM SPLITTING!
     * - Triangle clash {DSA200, CS101, MATH201} forces at least 3 timeslots.
     */
    public static GeneratedDataset generateSmallHandCheckableSample() {
        Map<String, Course> map = new HashMap<>();
        String[][] enrollments = {
            {"S01", "DSA200"}, {"S01", "CS101"}, {"S01", "MATH201"},
            {"S02", "DSA200"}, {"S02", "CS101"}, {"S02", "PHY101"},
            {"S03", "DSA200"}, {"S03", "CS102"}, {"S03", "ENG101"},
            {"S04", "DSA200"}, {"S04", "MATH201"},
            {"S05", "DSA200"}, {"S05", "CS102"},
            {"S06", "DSA200"}, {"S06", "PHY101"},
            {"S07", "DSA200"}, {"S07", "ENG101"},
            {"S08", "CS101"},  {"S08", "CS102"},
            {"S09", "MATH201"},{"S09", "PHY101"},
            {"S10", "ENG101"}, {"S10", "CS102"}
        };

        for (String[] pair : enrollments) {
            map.computeIfAbsent(pair[1], Course::new).addStudent(pair[0]);
        }

        // Small room capacities so DSA200 (7 students) splits cleanly across Hall-A (5) + Hall-B (4)
        List<Room> rooms = List.of(
            new Room("Hall-A", 5),
            new Room("Hall-B", 4),
            new Room("Hall-C", 4),
            new Room("Lab-02", 3)
        );

        return new GeneratedDataset(
            "Small Hand-Checkable Sample (10 students, 6 courses)",
            10,
            new ArrayList<>(map.values()),
            rooms
        );
    }

    /**
     * Generates a random university enrollment dataset of arbitrary size (tested up to 3000+ students).
     * Creates a mix of core courses (high enrollment -> triggers room splitting) and electives.
     */
    public static GeneratedDataset generateRandomDataset(int numStudents, int numCourses, long seed) {
        Random rng = new Random(seed);
        String[] prefixes = {"CS", "SE", "EE", "MATH", "PHY", "ENG", "HU", "DS", "AI", "ME"};

        List<Course> courses = new ArrayList<>(numCourses);
        for (int i = 0; i < numCourses; i++) {
            String code = prefixes[i % prefixes.length] + (101 + i);
            courses.add(new Course(code));
        }

        // Assign each student 3 to 5 unique courses; first 20% are popular core courses
        int coreCount = Math.max(2, numCourses / 5);
        for (int s = 1; s <= numStudents; s++) {
            String studentId = String.format("S%04d", s);
            int load = 3 + rng.nextInt(3); // 3..5 courses per student
            Set<Integer> chosen = new HashSet<>();

            while (chosen.size() < Math.min(load, numCourses)) {
                int idx;
                if (rng.nextDouble() < 0.45) {
                    idx = rng.nextInt(coreCount); // popular core course (larger size)
                } else {
                    idx = rng.nextInt(numCourses);
                }
                if (chosen.add(idx)) {
                    courses.get(idx).addStudent(studentId);
                }
            }
        }

        // Remove any empty courses
        courses.removeIf(c -> c.getEnrolledStudentsCount() == 0);

        // Scale room pool so big courses need room splitting, while total capacity can seat every slot
        int maxCourseSize = courses.stream().mapToInt(Course::getEnrolledStudentsCount).max().orElse(50);
        int hallCap = Math.max(60, (int) (maxCourseSize * 0.65)); // intentionally < largest course to exercise splitting

        List<Room> rooms = new ArrayList<>();
        rooms.add(new Room("Hall-A", hallCap));
        rooms.add(new Room("Hall-B", (int) (hallCap * 0.75)));
        rooms.add(new Room("Hall-C", (int) (hallCap * 0.60)));
        rooms.add(new Room("Lab-02", Math.max(30, (int) (hallCap * 0.40))));
        rooms.add(new Room("ExamHall-D", hallCap));
        rooms.add(new Room("ExamHall-E", (int) (hallCap * 0.70)));
        rooms.add(new Room("Room-201", Math.max(40, (int) (hallCap * 0.50))));
        rooms.add(new Room("Room-202", Math.max(40, (int) (hallCap * 0.50))));

        return new GeneratedDataset(
            "Random Dataset (" + numStudents + " students, " + courses.size() + " courses)",
            numStudents,
            courses,
            rooms
        );
    }
}
