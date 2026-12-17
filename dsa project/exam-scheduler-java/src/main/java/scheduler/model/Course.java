package scheduler.model;

import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Represents a single course and the set of unique students enrolled in it.
 * Uses HashSet for O(1) duplicate prevention and fast clash detection.
 */
public class Course {
    private final String courseCode;
    private final Set<String> enrolledStudents;

    public Course(String courseCode) {
        this.courseCode = courseCode.trim();
        this.enrolledStudents = new HashSet<>();
    }

    public void addStudent(String studentId) {
        if (studentId != null && !studentId.isBlank()) {
            enrolledStudents.add(studentId.trim());
        }
    }

    public String getCourseCode() {
        return courseCode;
    }

    public Set<String> getEnrolledStudentsSet() {
        return Collections.unmodifiableSet(enrolledStudents);
    }

    public int getEnrolledStudentsCount() {
        return enrolledStudents.size();
    }

    /**
     * Checks if this course shares at least one student with another course.
     * Iterates over the smaller set for O(min(|A|, |B|)) time.
     */
    public boolean hasStudentClash(Course other) {
        Set<String> smaller = this.enrolledStudents.size() <= other.enrolledStudents.size()
                ? this.enrolledStudents : other.enrolledStudents;
        Set<String> larger = (smaller == this.enrolledStudents)
                ? other.enrolledStudents : this.enrolledStudents;
        for (String student : smaller) {
            if (larger.contains(student)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Course that)) return false;
        return Objects.equals(courseCode, that.courseCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(courseCode);
    }

    @Override
    public String toString() {
        return courseCode + " (" + enrolledStudents.size() + " students)";
    }
}
