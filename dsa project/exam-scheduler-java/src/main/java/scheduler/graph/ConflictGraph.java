package scheduler.graph;

import scheduler.model.Course;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Conflict Graph using an Adjacency List representation.
 * - Each vertex is a Course.
 * - An undirected edge connects two courses if at least one student is enrolled in both.
 *
 * Built ONCE from student enrollments and reused by both DSATUR and Welsh-Powell.
 * Uses an inverted student->courses index so graph construction is fast even for 3000+ students.
 *
 * Owner: Muhammad Bin Shahzad (542809)
 */
public class ConflictGraph {
    private final List<Course> courses;
    private final Map<Course, Set<Course>> adjacencyList;
    private int edgeCount;
    private long buildTimeNanos;

    public ConflictGraph(List<Course> courses) {
        long start = System.nanoTime();
        this.courses = new ArrayList<>(courses);
        this.adjacencyList = new HashMap<>();
        this.edgeCount = 0;

        for (Course c : this.courses) {
            adjacencyList.put(c, new HashSet<>());
        }

        // Fast O(sum of student course-pairs) graph construction via student -> courses map
        Map<String, List<Course>> studentToCourses = new HashMap<>();
        for (Course c : this.courses) {
            for (String studentId : c.getEnrolledStudentsSet()) {
                studentToCourses.computeIfAbsent(studentId, k -> new ArrayList<>()).add(c);
            }
        }

        for (List<Course> enrolled : studentToCourses.values()) {
            int n = enrolled.size();
            for (int i = 0; i < n; i++) {
                Course c1 = enrolled.get(i);
                Set<Course> adj1 = adjacencyList.get(c1);
                for (int j = i + 1; j < n; j++) {
                    Course c2 = enrolled.get(j);
                    if (adj1.add(c2)) {
                        adjacencyList.get(c2).add(c1);
                        edgeCount++;
                    }
                }
            }
        }

        this.buildTimeNanos = System.nanoTime() - start;
    }

    public List<Course> getCourses() {
        return Collections.unmodifiableList(courses);
    }

    public Set<Course> getNeighbors(Course course) {
        return Collections.unmodifiableSet(adjacencyList.getOrDefault(course, Collections.emptySet()));
    }

    public int getDegree(Course course) {
        return adjacencyList.getOrDefault(course, Collections.emptySet()).size();
    }

    public int getVertexCount() {
        return courses.size();
    }

    public int getEdgeCount() {
        return edgeCount;
    }

    public double getBuildTimeMs() {
        return buildTimeNanos / 1_000_000.0;
    }
}
