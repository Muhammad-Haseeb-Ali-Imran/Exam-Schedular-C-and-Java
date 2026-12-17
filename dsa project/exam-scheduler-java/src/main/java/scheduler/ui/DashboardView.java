package scheduler.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import scheduler.algorithm.DSaturScheduler;
import scheduler.algorithm.RoomAllocator;
import scheduler.algorithm.WelshPowellScheduler;
import scheduler.graph.ConflictGraph;
import scheduler.io.CppBackendBridge;
import scheduler.io.FileDataLoader;
import scheduler.model.Course;
import scheduler.model.Room;
import scheduler.model.ScheduledExam;
import scheduler.testing.BenchmarkRunner;
import scheduler.testing.RandomDataGenerator;
import scheduler.testing.ScheduleChecker;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Main Dashboard View:
 * - Load enrollments/rooms from Excel (.xlsx) or CSV (.csv)
 * - 1-click Small Hand-Checkable Sample & Random 3000-Student Generator
 * - Run DSATUR or Welsh-Powell (reusing the same ConflictGraph!)
 * - Automatic ScheduleChecker verification badge
 * - 1-click DSATUR vs Welsh-Powell Benchmark (100 -> 3000 students)
 * - Color-coded Timetable showing Room Splitting
 */
public class DashboardView {
    private final Scene scene;
    private final List<Course> loadedCourses = new ArrayList<>();
    private final List<Room> loadedRooms = new ArrayList<>(FileDataLoader.getDefaultRooms());
    private ConflictGraph cachedGraph = null;

    private final TextArea logArea;
    private final Label statusLabel;
    private final Label checkerLabel;
    private final TableView<ScheduledExam> table;
    private final ComboBox<String> algorithmBox;

    public DashboardView(Stage stage, Runnable onBackToLogin) {
        VBox root = new VBox(14);
        root.setAlignment(Pos.TOP_CENTER);
        root.setPadding(new Insets(22, 28, 22, 28));
        root.setStyle("-fx-background-color: linear-gradient(to right bottom, #4b0707, #04182c);");

        Label title = new Label("Clash-Free Exam Scheduler Dashboard");
        title.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #2ecc71; "
                + "-fx-effect: dropshadow(gaussian, rgba(46, 204, 113, 0.7), 12, 0, 0, 0);");

        // --- Row 1: Data Loading & Generators ---
        Button uploadEnrollBtn = makeButton("Upload Enrollments", "#38b2ac");
        Button uploadRoomsBtn  = makeButton("Upload Rooms", "#2b6cb0");
        Button sampleBtn       = makeButton("Small Hand-Check Sample", "#805ad5");
        Button random3kBtn     = makeButton("Random 3000 Students", "#d69e2e");

        HBox dataBar = new HBox(12, uploadEnrollBtn, uploadRoomsBtn, sampleBtn, random3kBtn);
        dataBar.setAlignment(Pos.CENTER);

        // --- Row 2: Algorithm, Run, Benchmark, Theme, Back ---
        algorithmBox = new ComboBox<>();
        algorithmBox.getItems().addAll("DSATUR (Recommended)", "Welsh-Powell");
        algorithmBox.getSelectionModel().selectFirst();
        algorithmBox.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-background-radius: 14; -fx-padding: 4 10;");

        Button generateBtn  = makeButton("Generate Schedule", "#3182ce");
        Button benchmarkBtn = makeButton("Benchmark (DSATUR vs WP)", "#e53e3e");
        Button backBtn      = makeButton("Back to Login", "#718096");

        CheckBox darkModeToggle = new CheckBox("Dark Mode");
        darkModeToggle.setSelected(true);
        darkModeToggle.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");
        darkModeToggle.selectedProperty().addListener((obs, oldVal, isDark) -> {
            if (isDark) {
                root.setStyle("-fx-background-color: linear-gradient(to right bottom, #4b0707, #04182c);");
                darkModeToggle.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");
            } else {
                root.setStyle("-fx-background-color: linear-gradient(to right bottom, #ecf0f1, #bdc3c7);");
                darkModeToggle.setStyle("-fx-text-fill: #2c3e50; -fx-font-weight: bold;");
            }
        });

        HBox actionBar = new HBox(12, algorithmBox, generateBtn, benchmarkBtn, darkModeToggle, backBtn);
        actionBar.setAlignment(Pos.CENTER);

        // --- Status & Checker Banner ---
        statusLabel = new Label("No data loaded | Default rooms: " + loadedRooms.size());
        statusLabel.setStyle("-fx-text-fill: #f6ad55; -fx-font-size: 13px; -fx-font-weight: bold;");

        checkerLabel = new Label("Checker: Waiting for schedule...");
        checkerLabel.setStyle("-fx-text-fill: #cbd5e0; -fx-font-size: 13px; -fx-font-weight: bold;");

        HBox statusBar = new HBox(24, statusLabel, checkerLabel);
        statusBar.setAlignment(Pos.CENTER);

        // --- Log Area ---
        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setPrefHeight(190);
        logArea.setText("System Ready:\n"
                + "1. Upload an Excel/CSV enrollment file, OR click 'Small Hand-Check Sample' / 'Random 3000 Students'.\n"
                + "2. Choose DSATUR or Welsh-Powell and click 'Generate Schedule'.\n"
                + "3. Click 'Benchmark (DSATUR vs WP)' to compare both algorithms up to 3000 students.");
        logArea.setStyle(
            "-fx-control-inner-background: #1e293b; -fx-text-fill: #e2e8f0; "
            + "-fx-font-size: 13px; -fx-font-family: 'Consolas', 'Courier New', monospace; "
            + "-fx-border-color: #1abc9c; -fx-border-radius: 8; -fx-border-width: 2px;"
        );

        // --- Schedule Table ---
        table = buildScheduleTable();
        VBox.setVgrow(table, Priority.ALWAYS);

        // --- Event Handlers ---
        uploadEnrollBtn.setOnAction(e -> handleUploadEnrollments(stage));
        uploadRoomsBtn.setOnAction(e -> handleUploadRooms(stage));
        sampleBtn.setOnAction(e -> loadDataset(RandomDataGenerator.generateSmallHandCheckableSample()));
        random3kBtn.setOnAction(e -> loadDataset(RandomDataGenerator.generateRandomDataset(3000, 80, System.currentTimeMillis())));
        generateBtn.setOnAction(e -> handleGenerateSchedule());
        benchmarkBtn.setOnAction(e -> handleBenchmark());
        backBtn.setOnAction(e -> onBackToLogin.run());

        root.getChildren().addAll(title, dataBar, actionBar, statusBar, logArea, table);
        this.scene = new Scene(root, 1020, 720);
    }

    public Scene getScene() {
        return scene;
    }

    private Button makeButton(String text, String hexColor) {
        Button btn = new Button(text);
        btn.setCursor(Cursor.HAND);
        String baseStyle = "-fx-background-color: " + hexColor + "; -fx-text-fill: white; "
                + "-fx-font-size: 13px; -fx-font-weight: bold; -fx-background-radius: 16; -fx-padding: 9 16;";
        btn.setStyle(baseStyle);
        btn.setOnMouseEntered(e -> btn.setStyle(baseStyle + "-fx-scale-x: 1.04; -fx-scale-y: 1.04;"));
        btn.setOnMouseExited(e -> btn.setStyle(baseStyle));
        return btn;
    }

    @SuppressWarnings("unchecked")
    private TableView<ScheduledExam> buildScheduleTable() {
        TableView<ScheduledExam> tv = new TableView<>();
        tv.setStyle("-fx-font-size: 13px;");

        TableColumn<ScheduledExam, String> courseCol = new TableColumn<>("Course");
        courseCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCourse().getCourseCode()));
        courseCol.setPrefWidth(110);

        TableColumn<ScheduledExam, String> studentsCol = new TableColumn<>("Students");
        studentsCol.setCellValueFactory(d -> new SimpleStringProperty(
                String.valueOf(d.getValue().getCourse().getEnrolledStudentsCount())));
        studentsCol.setPrefWidth(90);

        TableColumn<ScheduledExam, String> roomCol = new TableColumn<>("Room(s)");
        roomCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRoomsDisplay()));
        roomCol.setPrefWidth(340);

        TableColumn<ScheduledExam, String> seatsCol = new TableColumn<>("Total Seats");
        seatsCol.setCellValueFactory(d -> new SimpleStringProperty(
                String.valueOf(d.getValue().getTotalAssignedCapacity())));
        seatsCol.setPrefWidth(95);

        TableColumn<ScheduledExam, String> dayCol = new TableColumn<>("Day");
        dayCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTimeslot().getDay()));
        dayCol.setPrefWidth(120);

        TableColumn<ScheduledExam, String> timeCol = new TableColumn<>("Time");
        timeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTimeslot().getTime()));
        timeCol.setPrefWidth(110);

        tv.getColumns().addAll(courseCol, studentsCol, roomCol, seatsCol, dayCol, timeCol);

        tv.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(ScheduledExam item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("");
                    return;
                }
                if (item.isSplitAcrossRooms()) {
                    setStyle("-fx-background-color: #d6bcfa;"); // Highlight split-room courses
                } else {
                    String room = item.getPrimaryRoomName();
                    if (room.equals("Hall-A")) setStyle("-fx-background-color: #81c992;");
                    else if (room.equals("Hall-B")) setStyle("-fx-background-color: #c0b15f;");
                    else if (room.equals("Hall-C")) setStyle("-fx-background-color: #5296b1;");
                    else setStyle("-fx-background-color: #cbd5e0;");
                }
            }
        });
        return tv;
    }

    private void log(String msg) {
        logArea.appendText("\n" + msg);
    }

    private void handleUploadEnrollments(Stage stage) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select Student Enrollments (.xlsx or .csv)");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel & CSV Files", "*.xlsx", "*.csv"));
        File file = fc.showOpenDialog(stage);
        if (file == null) {
            log("[WARNING] Enrollment upload cancelled.");
            return;
        }
        List<Course> courses = FileDataLoader.loadEnrollments(file, this::log);
        if (!courses.isEmpty()) {
            loadedCourses.clear();
            loadedCourses.addAll(courses);
            cachedGraph = new ConflictGraph(loadedCourses);
            log(String.format("[GRAPH] Built ConflictGraph ONCE: %d courses, %d clash edges in %.2f ms.",
                    cachedGraph.getVertexCount(), cachedGraph.getEdgeCount(), cachedGraph.getBuildTimeMs()));
            updateStatus("Loaded: " + loadedCourses.size() + " courses | Rooms: " + loadedRooms.size(), "#48bb78");
        }
    }

    private void handleUploadRooms(Stage stage) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select Rooms File (.xlsx or .csv)");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel & CSV Files", "*.xlsx", "*.csv"));
        File file = fc.showOpenDialog(stage);
        if (file == null) return;

        List<Room> rooms = FileDataLoader.loadRooms(file, this::log);
        if (!rooms.isEmpty()) {
            loadedRooms.clear();
            loadedRooms.addAll(rooms);
            updateStatus("Courses: " + loadedCourses.size() + " | Custom Rooms: " + loadedRooms.size(), "#48bb78");
        }
    }

    private void loadDataset(RandomDataGenerator.GeneratedDataset ds) {
        loadedCourses.clear();
        loadedCourses.addAll(ds.getCourses());
        loadedRooms.clear();
        loadedRooms.addAll(ds.getRooms());
        cachedGraph = new ConflictGraph(loadedCourses);

        logArea.clear();
        logArea.setText("[DATASET] Loaded " + ds.getName());
        log(String.format("[GRAPH] Built ConflictGraph ONCE: %d courses, %d clash edges in %.2f ms.",
                cachedGraph.getVertexCount(), cachedGraph.getEdgeCount(), cachedGraph.getBuildTimeMs()));
        log("[ROOMS] Available rooms: " + loadedRooms);
        updateStatus(ds.getName() + " | Rooms: " + loadedRooms.size(), "#48bb78");
        checkerLabel.setText("Checker: Ready - click Generate Schedule");
        checkerLabel.setStyle("-fx-text-fill: #cbd5e0; -fx-font-size: 13px; -fx-font-weight: bold;");
    }

    private void handleGenerateSchedule() {
        if (loadedCourses.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("No Data Loaded");
            alert.setHeaderText("Please load course data first");
            alert.setContentText("Upload an Excel/CSV file, or click 'Small Hand-Check Sample' or 'Random 3000 Students'.");
            alert.showAndWait();
            return;
        }

        if (cachedGraph == null) {
            cachedGraph = new ConflictGraph(loadedCourses);
        }

        boolean useDSatur = algorithmBox.getSelectionModel().getSelectedIndex() == 0;
        String algoName = useDSatur ? "DSATUR" : "Welsh-Powell";

        log("\n--- Running " + algoName + " via C++ Backend (exam_scheduler.exe) ---");
        List<ScheduledExam> schedule;
        try {
            schedule = CppBackendBridge.runSchedule(loadedCourses, loadedRooms, useDSatur, this::log);
        } catch (Exception ex) {
            log("[ERROR] C++ Backend failed: " + ex.getMessage());
            checkerLabel.setText("C++ BACKEND ERROR!");
            checkerLabel.setStyle("-fx-text-fill: #fc8181; -fx-font-size: 13px; -fx-font-weight: bold;");
            return;
        }

        table.getItems().setAll(schedule);

        // Run Independent Schedule Checker
        ScheduleChecker.CheckReport report = ScheduleChecker.verify(loadedCourses, schedule);
        log(report.toSummary());
        if (!report.isPassed()) {
            for (String err : report.getErrors()) {
                log("  -> " + err);
            }
            checkerLabel.setText("CHECKER FAILED!");
            checkerLabel.setStyle("-fx-text-fill: #fc8181; -fx-font-size: 13px; -fx-font-weight: bold;");
        } else {
            checkerLabel.setText(String.format("VERIFIED (C++): 0 Clashes | 100%% Seated | %d Slots | %d Split",
                    report.getTimeslotsUsed(), report.getSplitCoursesCount()));
            checkerLabel.setStyle("-fx-text-fill: #68d391; -fx-font-size: 13px; -fx-font-weight: bold;");
        }
    }

    private void handleBenchmark() {
        logArea.clear();
        logArea.setText("[BENCHMARK] Running C++ DSATUR vs Welsh-Powell on 100, 500, 1000, and 3000 students...");
        try {
            boolean allPass = CppBackendBridge.runBenchmark(this::log);
            checkerLabel.setText(allPass ? "C++ BENCHMARK: ALL PASSED (up to 3000 students)" : "BENCHMARK: CHECK FAILED");
            checkerLabel.setStyle("-fx-text-fill: " + (allPass ? "#68d391" : "#fc8181")
                    + "; -fx-font-size: 13px; -fx-font-weight: bold;");
        } catch (Exception ex) {
            log("[ERROR] C++ Benchmark failed: " + ex.getMessage());
            checkerLabel.setText("C++ BACKEND ERROR!");
            checkerLabel.setStyle("-fx-text-fill: #fc8181; -fx-font-size: 13px; -fx-font-weight: bold;");
        }
    }

    private void updateStatus(String text, String colorHex) {
        statusLabel.setText(text);
        statusLabel.setStyle("-fx-text-fill: " + colorHex + "; -fx-font-size: 13px; -fx-font-weight: bold;");
    }
}
