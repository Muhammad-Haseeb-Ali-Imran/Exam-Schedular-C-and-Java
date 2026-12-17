package scheduler.testing;

import scheduler.algorithm.DSaturScheduler;
import scheduler.algorithm.RoomAllocator;
import scheduler.algorithm.WelshPowellScheduler;
import scheduler.graph.ConflictGraph;
import scheduler.model.ScheduledExam;

import java.util.ArrayList;
import java.util.List;

/**
 * Benchmarks DSATUR vs Welsh-Powell across datasets of increasing size (up to 3000 students).
 * Builds the ConflictGraph ONCE per dataset and reuses it for both algorithms.
 * Verifies EVERY generated schedule with ScheduleChecker.
 */
public class BenchmarkRunner {

    public static class BenchmarkRow {
        public final int students;
        public final int courses;
        public final int edges;
        public final double graphBuildMs;
        public final int dsaturColors;
        public final int dsaturFinalSlots;
        public final double dsaturMs;
        public final boolean dsaturValid;
        public final int wpColors;
        public final int wpFinalSlots;
        public final double wpMs;
        public final boolean wpValid;
        public final int splitCourses;

        public BenchmarkRow(int students, int courses, int edges, double graphBuildMs,
                            int dsaturColors, int dsaturFinalSlots, double dsaturMs, boolean dsaturValid,
                            int wpColors, int wpFinalSlots, double wpMs, boolean wpValid, int splitCourses) {
            this.students = students;
            this.courses = courses;
            this.edges = edges;
            this.graphBuildMs = graphBuildMs;
            this.dsaturColors = dsaturColors;
            this.dsaturFinalSlots = dsaturFinalSlots;
            this.dsaturMs = dsaturMs;
            this.dsaturValid = dsaturValid;
            this.wpColors = wpColors;
            this.wpFinalSlots = wpFinalSlots;
            this.wpMs = wpMs;
            this.wpValid = wpValid;
            this.splitCourses = splitCourses;
        }
    }

    public static List<BenchmarkRow> runStandardBenchmarks() {
        int[][] configs = {
            {100,  20},
            {500,  40},
            {1000, 60},
            {3000, 80}
        };

        List<BenchmarkRow> rows = new ArrayList<>();
        for (int i = 0; i < configs.length; i++) {
            int students = configs[i][0];
            int courses = configs[i][1];
            RandomDataGenerator.GeneratedDataset ds =
                    RandomDataGenerator.generateRandomDataset(students, courses, 42L + i);

            // Build graph ONCE and reuse
            ConflictGraph graph = new ConflictGraph(ds.getCourses());

            // 1. DSATUR
            DSaturScheduler.ColoringResult dsRes = DSaturScheduler.colorGraph(graph);
            List<ScheduledExam> dsSched = RoomAllocator.allocateRooms(
                    graph, dsRes.getColorAssignment(), ds.getRooms(), msg -> {});
            ScheduleChecker.CheckReport dsCheck = ScheduleChecker.verify(ds.getCourses(), dsSched);

            // 2. Welsh-Powell
            DSaturScheduler.ColoringResult wpRes = WelshPowellScheduler.colorGraph(graph);
            List<ScheduledExam> wpSched = RoomAllocator.allocateRooms(
                    graph, wpRes.getColorAssignment(), ds.getRooms(), msg -> {});
            ScheduleChecker.CheckReport wpCheck = ScheduleChecker.verify(ds.getCourses(), wpSched);

            rows.add(new BenchmarkRow(
                students, graph.getVertexCount(), graph.getEdgeCount(), graph.getBuildTimeMs(),
                dsRes.getColorsUsed(), dsCheck.getTimeslotsUsed(), dsRes.getRuntimeMs(), dsCheck.isPassed(),
                wpRes.getColorsUsed(), wpCheck.getTimeslotsUsed(), wpRes.getRuntimeMs(), wpCheck.isPassed(),
                dsCheck.getSplitCoursesCount()
            ));
        }
        return rows;
    }

    public static String formatBenchmarkTable(List<BenchmarkRow> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n==================== DSATUR vs WELSH-POWELL BENCHMARK ====================\n");
        sb.append(String.format("%-9s | %-7s | %-6s | %-10s | %-15s | %-15s | %-6s | %-6s\n",
                "Students", "Courses", "Edges", "Graph(ms)", "DSATUR(sl/ms)", "WP(sl/ms)", "Splits", "Check"));
        sb.append("--------------------------------------------------------------------------\n");
        for (BenchmarkRow r : rows) {
            sb.append(String.format("%-9d | %-7d | %-6d | %10.2f | %2d sl / %6.2fms | %2d sl / %6.2fms | %-6d | %s\n",
                    r.students, r.courses, r.edges, r.graphBuildMs,
                    r.dsaturColors, r.dsaturMs,
                    r.wpColors, r.wpMs,
                    r.splitCourses,
                    (r.dsaturValid && r.wpValid) ? "PASS" : "FAIL"));
        }
        sb.append("==========================================================================\n");
        return sb.toString();
    }

    /**
     * Standalone CLI runner for quick terminal verification & benchmarking.
     */
    public static void main(String[] args) {
        // 1. Hand-checkable small sample
        RandomDataGenerator.GeneratedDataset sample = RandomDataGenerator.generateSmallHandCheckableSample();
        ConflictGraph sampleGraph = new ConflictGraph(sample.getCourses());
        DSaturScheduler.ColoringResult sampleColoring = DSaturScheduler.colorGraph(sampleGraph);
        List<ScheduledExam> sampleSched = RoomAllocator.allocateRooms(
                sampleGraph, sampleColoring.getColorAssignment(), sample.getRooms(), System.out::println);
        ScheduleChecker.CheckReport sampleCheck = ScheduleChecker.verify(sample.getCourses(), sampleSched);

        System.out.println("\n=== " + sample.getName() + " ===");
        System.out.println("Graph: " + sampleGraph.getVertexCount() + " courses, "
                + sampleGraph.getEdgeCount() + " clash edges (built in "
                + String.format("%.2f ms", sampleGraph.getBuildTimeMs()) + ")");
        for (ScheduledExam ex : sampleSched) {
            System.out.println("  " + ex);
        }
        System.out.println(sampleCheck.toSummary());

        // 2. Full scaling benchmark up to 3000 students
        List<BenchmarkRow> rows = runStandardBenchmarks();
        System.out.println(formatBenchmarkTable(rows));

        boolean allPass = sampleCheck.isPassed() && rows.stream().allMatch(r -> r.dsaturValid && r.wpValid);
        if (!allPass) {
            System.exit(1);
        }
    }
}
