package scheduler.io;

import scheduler.model.Course;
import scheduler.model.Room;
import scheduler.model.ScheduledExam;
import scheduler.model.Timeslot;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Connects the JavaFX frontend (DashboardView) to the modular C++ backend
 * (c++ implementation/exam_scheduler.exe) using ProcessBuilder + CSV/stdout.
 */
public class CppBackendBridge {

    public static Path findBackendExecutable() {
        List<Path> candidates = List.of(
            Paths.get("..", "..", "c++ implementation", "exam_scheduler.exe"),
            Paths.get("c++ implementation", "exam_scheduler.exe"),
            Paths.get("..", "c++ implementation", "exam_scheduler.exe")
        );
        for (Path p : candidates) {
            Path abs = p.toAbsolutePath().normalize();
            if (Files.isRegularFile(abs)) {
                return abs;
            }
        }
        return null;
    }

    public static List<ScheduledExam> runSchedule(
            List<Course> courses,
            List<Room> rooms,
            boolean useDsatur,
            Consumer<String> log) throws Exception {

        Path exe = findBackendExecutable();
        if (exe == null) {
            throw new IllegalStateException(
                "C++ backend not found (expected 'c++ implementation/exam_scheduler.exe'). Compile it with run.bat first.");
        }

        Path tempDir = Files.createTempDirectory("exam_sched_cpp_");
        Path enrollCsv = tempDir.resolve("enrollments.csv");
        Path roomsCsv = tempDir.resolve("rooms.csv");
        Path outScheduleCsv = tempDir.resolve("schedule.csv");

        try {
            // 1. Export Java courses & rooms to temp CSVs
            try (BufferedWriter bw = new BufferedWriter(new FileWriter(enrollCsv.toFile(), StandardCharsets.UTF_8))) {
                bw.write("StudentID,CourseCode\n");
                for (Course c : courses) {
                    for (String sid : c.getEnrolledStudentsSet()) {
                        bw.write(sid + "," + c.getCourseCode() + "\n");
                    }
                }
            }

            try (BufferedWriter bw = new BufferedWriter(new FileWriter(roomsCsv.toFile(), StandardCharsets.UTF_8))) {
                bw.write("RoomName,Capacity\n");
                for (Room r : rooms) {
                    bw.write(r.getRoomName() + "," + r.getCapacity() + "\n");
                }
            }

            // 2. Run C++ backend: exam_scheduler.exe run <enroll.csv> <rooms.csv> <dsatur|wp> <out_schedule.csv>
            String algoArg = useDsatur ? "dsatur" : "wp";
            ProcessBuilder pb = new ProcessBuilder(
                exe.toString(),
                "run",
                enrollCsv.toString(),
                roomsCsv.toString(),
                algoArg,
                outScheduleCsv.toString()
            );
            pb.redirectErrorStream(true);
            Process proc = pb.start();

            try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    log.accept("[C++] " + line);
                }
            }

            int exit = proc.waitFor();
            if (exit != 0 || !Files.isRegularFile(outScheduleCsv)) {
                throw new RuntimeException("C++ backend failed with exit code " + exit);
            }

            // 3. Parse schedule.csv back into List<ScheduledExam>
            return parseScheduleCsv(outScheduleCsv.toFile(), courses, rooms);
        } finally {
            Files.deleteIfExists(enrollCsv);
            Files.deleteIfExists(roomsCsv);
            Files.deleteIfExists(outScheduleCsv);
            Files.deleteIfExists(tempDir);
        }
    }

    public static boolean runBenchmark(Consumer<String> log) throws Exception {
        Path exe = findBackendExecutable();
        if (exe == null) {
            throw new IllegalStateException(
                "C++ backend not found (expected 'c++ implementation/exam_scheduler.exe').");
        }

        ProcessBuilder pb = new ProcessBuilder(exe.toString(), "bench");
        pb.redirectErrorStream(true);
        Process proc = pb.start();

        boolean allPass = true;
        boolean sawRow = false;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                log.accept(line);
                if (line.contains("| PASS") || line.contains("| FAIL")) {
                    sawRow = true;
                    if (line.contains("| FAIL")) allPass = false;
                }
            }
        }
        int exit = proc.waitFor();
        return exit == 0 && sawRow && allPass;
    }

    private static List<ScheduledExam> parseScheduleCsv(File csvFile, List<Course> courses, List<Room> rooms) throws Exception {
        Map<String, Course> courseByCode = new HashMap<>();
        for (Course c : courses) courseByCode.put(c.getCourseCode(), c);

        Map<String, Room> roomByName = new HashMap<>();
        for (Room r : rooms) roomByName.put(r.getRoomName(), r);

        List<ScheduledExam> result = new ArrayList<>();
        List<String> lines = Files.readAllLines(csvFile.toPath(), StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) continue;

            // Format: Course,Students,Day,Slot,Rooms
            String[] parts = line.split(",", 5);
            if (parts.length < 5) continue;

            Course course = courseByCode.get(parts[0].trim());
            if (course == null) continue;

            int day = Integer.parseInt(parts[2].trim());
            int slot = Integer.parseInt(parts[3].trim());
            int slotIndex = (day - 1) * 3 + (slot - 1);
            Timeslot ts = Timeslot.fromIndex(slotIndex);

            List<ScheduledExam.RoomAllocation> allocs = new ArrayList<>();
            String[] roomTokens = parts[4].trim().split("\\+");
            for (String tok : roomTokens) {
                String t = tok.trim();
                int colon = t.lastIndexOf(':');
                if (colon <= 0) continue;
                String rName = t.substring(0, colon).trim();
                int seats = Integer.parseInt(t.substring(colon + 1).trim());
                Room r = roomByName.getOrDefault(rName, new Room(rName, seats));
                allocs.add(new ScheduledExam.RoomAllocation(r, seats));
            }

            result.add(new ScheduledExam(course, ts, allocs));
        }
        return result;
    }
}
