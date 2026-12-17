package scheduler.io;

import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import scheduler.model.Course;
import scheduler.model.Room;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Loads Student Enrollments and Room lists from Excel (.xlsx) or CSV (.csv) files.
 * Uses HashMap for fast deduplication and Apache POI DataFormatter to handle both
 * text and numeric cell values safely.
 *
 * Owner: Muhammad Bin Shahzad (542809)
 */
public class FileDataLoader {

    public static List<Room> getDefaultRooms() {
        List<Room> rooms = new ArrayList<>();
        rooms.add(new Room("Hall-A", 100));
        rooms.add(new Room("Hall-C", 81));
        rooms.add(new Room("Hall-B", 60));
        rooms.add(new Room("Lab-02", 40));
        return rooms;
    }

    /**
     * Reads student enrollments (Column 1: StudentID, Column 2: CourseCode).
     */
    public static List<Course> loadEnrollments(File file, Consumer<String> log) {
        String name = file.getName().toLowerCase();
        if (name.endsWith(".csv")) {
            return loadEnrollmentsFromCsv(file, log);
        }
        return loadEnrollmentsFromExcel(file, log);
    }

    /**
     * Reads room capacities (Column 1: RoomName, Column 2: Capacity).
     */
    public static List<Room> loadRooms(File file, Consumer<String> log) {
        String name = file.getName().toLowerCase();
        if (name.endsWith(".csv")) {
            return loadRoomsFromCsv(file, log);
        }
        return loadRoomsFromExcel(file, log);
    }

    private static List<Course> loadEnrollmentsFromExcel(File file, Consumer<String> log) {
        Map<String, Course> courseMap = new HashMap<>();
        DataFormatter formatter = new DataFormatter();

        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(0);
            int rowsRead = 0;

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String studentId = formatter.formatCellValue(row.getCell(0)).trim();
                String courseCode = formatter.formatCellValue(row.getCell(1)).trim();

                if (!studentId.isEmpty() && !courseCode.isEmpty()) {
                    courseMap.computeIfAbsent(courseCode, Course::new).addStudent(studentId);
                    rowsRead++;
                }
            }
            log.accept("[SUCCESS] Loaded " + rowsRead + " enrollment rows across "
                    + courseMap.size() + " unique courses from " + file.getName());
        } catch (Exception e) {
            log.accept("[ERROR] Failed to read Excel enrollments: " + e.getMessage());
        }

        return new ArrayList<>(courseMap.values());
    }

    private static List<Course> loadEnrollmentsFromCsv(File file, Consumer<String> log) {
        Map<String, Course> courseMap = new HashMap<>();
        int rowsRead = 0;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            boolean header = true;
            while ((line = br.readLine()) != null) {
                if (header) { header = false; continue; }
                if (line.isBlank()) continue;
                String[] parts = line.split(",");
                if (parts.length >= 2) {
                    String studentId = parts[0].trim().replace("\"", "");
                    String courseCode = parts[1].trim().replace("\"", "");
                    if (!studentId.isEmpty() && !courseCode.isEmpty()) {
                        courseMap.computeIfAbsent(courseCode, Course::new).addStudent(studentId);
                        rowsRead++;
                    }
                }
            }
            log.accept("[SUCCESS] Loaded " + rowsRead + " CSV enrollment rows across "
                    + courseMap.size() + " unique courses from " + file.getName());
        } catch (Exception e) {
            log.accept("[ERROR] Failed to read CSV enrollments: " + e.getMessage());
        }

        return new ArrayList<>(courseMap.values());
    }

    private static List<Room> loadRoomsFromExcel(File file, Consumer<String> log) {
        List<Room> rooms = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();

        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(0);
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                String roomName = formatter.formatCellValue(row.getCell(0)).trim();
                String capStr = formatter.formatCellValue(row.getCell(1)).trim();
                if (!roomName.isEmpty() && !capStr.isEmpty()) {
                    rooms.add(new Room(roomName, Integer.parseInt(capStr)));
                }
            }
            log.accept("[SUCCESS] Loaded " + rooms.size() + " rooms from " + file.getName());
        } catch (Exception e) {
            log.accept("[ERROR] Failed to read Excel rooms: " + e.getMessage());
        }
        return rooms;
    }

    private static List<Room> loadRoomsFromCsv(File file, Consumer<String> log) {
        List<Room> rooms = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            boolean header = true;
            while ((line = br.readLine()) != null) {
                if (header) { header = false; continue; }
                if (line.isBlank()) continue;
                String[] parts = line.split(",");
                if (parts.length >= 2) {
                    String roomName = parts[0].trim().replace("\"", "");
                    int cap = Integer.parseInt(parts[1].trim().replace("\"", ""));
                    if (!roomName.isEmpty() && cap > 0) {
                        rooms.add(new Room(roomName, cap));
                    }
                }
            }
            log.accept("[SUCCESS] Loaded " + rooms.size() + " rooms from " + file.getName());
        } catch (Exception e) {
            log.accept("[ERROR] Failed to read CSV rooms: " + e.getMessage());
        }
        return rooms;
    }
}
