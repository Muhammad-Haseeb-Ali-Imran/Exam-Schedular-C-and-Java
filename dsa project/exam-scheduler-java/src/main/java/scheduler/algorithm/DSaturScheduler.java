package scheduler.algorithm;

import scheduler.graph.ConflictGraph;
import scheduler.model.Course;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * DSATUR (Degree of Saturation) Graph Coloring Algorithm.
 *
 * At each step:
 * 1. Pick the uncolored vertex (course) with the highest SATURATION DEGREE
 *    (number of distinct colors already used by its neighbors).
 * 2. Break ties by highest vertex DEGREE in the conflict graph (and then course code).
 * 3. Assign the smallest non-negative color (timeslot index) not used by any neighbor.
 * 4. Update saturation sets of all uncolored neighbors.
 *
 * Reference: Brelaz (1979) / Wikipedia DSatur & GCol exam timetabling case study.
 * Owner: Muhammad Bin Shahzad (542809)
 */
public class DSaturScheduler {

    public static class ColoringResult {
        private final Map<Course, Integer> colorAssignment;
        private final int colorsUsed;
        private final double runtimeMs;

        public ColoringResult(Map<Course, Integer> colorAssignment, int colorsUsed, double runtimeMs) {
            this.colorAssignment = colorAssignment;
            this.colorsUsed = colorsUsed;
            this.runtimeMs = runtimeMs;
        }

        public Map<Course, Integer> getColorAssignment() {
            return colorAssignment;
        }

        public int getColorsUsed() {
            return colorsUsed;
        }

        public double getRuntimeMs() {
            return runtimeMs;
        }
    }

    public static ColoringResult colorGraph(ConflictGraph graph) {
        long start = System.nanoTime();

        List<Course> courses = graph.getCourses();
        Map<Course, Integer> colorMap = new HashMap<>();
        Map<Course, Set<Integer>> neighborColors = new HashMap<>();
        Set<Course> uncolored = new HashSet<>(courses);

        for (Course c : courses) {
            neighborColors.put(c, new HashSet<>());
        }

        int maxColor = -1;

        while (!uncolored.isEmpty()) {
            // Select uncolored course with max saturation degree, tie-break by max graph degree
            Course best = null;
            int bestSat = -1;
            int bestDeg = -1;

            for (Course c : uncolored) {
                int sat = neighborColors.get(c).size();
                int deg = graph.getDegree(c);
                if (best == null
                        || sat > bestSat
                        || (sat == bestSat && deg > bestDeg)
                        || (sat == bestSat && deg == bestDeg
                            && c.getCourseCode().compareTo(best.getCourseCode()) < 0)) {
                    best = c;
                    bestSat = sat;
                    bestDeg = deg;
                }
            }

            // Assign smallest available color not present in neighborColors[best]
            Set<Integer> usedByNeighbors = neighborColors.get(best);
            int chosenColor = 0;
            while (usedByNeighbors.contains(chosenColor)) {
                chosenColor++;
            }

            colorMap.put(best, chosenColor);
            uncolored.remove(best);
            if (chosenColor > maxColor) {
                maxColor = chosenColor;
            }

            // Update saturation of uncolored neighbors
            for (Course neighbor : graph.getNeighbors(best)) {
                if (uncolored.contains(neighbor)) {
                    neighborColors.get(neighbor).add(chosenColor);
                }
            }
        }

        double runtimeMs = (System.nanoTime() - start) / 1_000_000.0;
        return new ColoringResult(colorMap, maxColor + 1, runtimeMs);
    }
}
