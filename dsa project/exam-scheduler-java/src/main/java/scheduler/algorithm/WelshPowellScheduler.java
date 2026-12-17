package scheduler.algorithm;

import scheduler.graph.ConflictGraph;
import scheduler.model.Course;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Welsh-Powell Graph Coloring Algorithm.
 *
 * Used as a second method to compare against DSATUR on timeslots used and runtime:
 * 1. Sort all vertices (courses) in descending order of degree (conflict count).
 * 2. Repeatedly pick the next color (timeslot) and greedily assign it to every
 *    uncolored course in sorted order that is not adjacent to any course already
 *    assigned that color.
 *
 * Owner: Muhammad Haseeb Ali Imran (558412)
 */
public class WelshPowellScheduler {

    public static DSaturScheduler.ColoringResult colorGraph(ConflictGraph graph) {
        long start = System.nanoTime();

        List<Course> sortedCourses = new ArrayList<>(graph.getCourses());
        sortedCourses.sort((c1, c2) -> {
            int cmp = Integer.compare(graph.getDegree(c2), graph.getDegree(c1));
            return cmp != 0 ? cmp : c1.getCourseCode().compareTo(c2.getCourseCode());
        });

        Map<Course, Integer> colorMap = new HashMap<>();
        int currentColor = 0;

        while (colorMap.size() < sortedCourses.size()) {
            List<Course> coursesInColor = new ArrayList<>();

            for (Course course : sortedCourses) {
                if (colorMap.containsKey(course)) continue;

                Set<Course> neighbors = graph.getNeighbors(course);
                boolean clashes = false;
                for (Course alreadyColored : coursesInColor) {
                    if (neighbors.contains(alreadyColored)) {
                        clashes = true;
                        break;
                    }
                }

                if (!clashes) {
                    colorMap.put(course, currentColor);
                    coursesInColor.add(course);
                }
            }
            currentColor++;
        }

        double runtimeMs = (System.nanoTime() - start) / 1_000_000.0;
        return new DSaturScheduler.ColoringResult(colorMap, currentColor, runtimeMs);
    }
}
