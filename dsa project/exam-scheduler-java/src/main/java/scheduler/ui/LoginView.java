package scheduler.ui;

import javafx.animation.AnimationTimer;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Random;

/**
 * Animated Login Screen with NUST logo, falling particle animation,
 * password check (admin123), About dialog (with group credits), and Exit button.
 */
public class LoginView {
    private final Scene scene;
    private final PasswordField passwordField;
    private final Label messageLabel;

    public LoginView(Runnable onLoginSuccess) {
        StackPane root = new StackPane();
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: linear-gradient(to bottom right, #141E30, #243B55);");

        // Optional NUST logo
        try {
            InputStream logoStream = getClass().getResourceAsStream("/nust.jpg");
            if (logoStream != null) {
                ImageView imageView = new ImageView(new Image(logoStream));
                imageView.setTranslateY(-150);
                imageView.setFitWidth(300);
                imageView.setPreserveRatio(true);
                root.getChildren().add(imageView);
            }
        } catch (Exception ignored) {}

        // 200 animated particles
        int numBalls = 200;
        ArrayList<Circle> balls = new ArrayList<>();
        double[] xVel = new double[numBalls];
        double[] yVel = new double[numBalls];
        Random random = new Random();

        for (int i = 0; i < numBalls; i++) {
            Circle ball = new Circle(random.nextInt(4) + 1, Color.WHITE);
            ball.setOpacity(random.nextDouble());
            ball.setTranslateX(random.nextInt(600) - 300);
            ball.setTranslateY(random.nextInt(600) - 300);
            xVel[i] = random.nextDouble() * 3 - 1.5;
            yVel[i] = random.nextDouble() * 2 + 0.5;
            balls.add(ball);
            root.getChildren().add(ball);
        }

        AnimationTimer timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                for (int i = 0; i < numBalls; i++) {
                    Circle s = balls.get(i);
                    s.setTranslateX(s.getTranslateX() + xVel[i]);
                    s.setTranslateY(s.getTranslateY() + yVel[i]);
                    if (s.getTranslateX() < -300) s.setTranslateX(300);
                    if (s.getTranslateX() > 300) s.setTranslateX(-300);
                    if (s.getTranslateY() > 300) {
                        s.setTranslateY(-300);
                        s.setTranslateX(random.nextInt(600) - 300);
                    }
                }
            }
        };
        timer.start();

        passwordField = new PasswordField();
        passwordField.setMaxWidth(220);
        passwordField.setPromptText("Enter password");
        passwordField.setStyle("-fx-background-radius: 10; -fx-padding: 10;");

        messageLabel = new Label("Please enter the password!");
        messageLabel.setTranslateY(42);
        messageLabel.setStyle("-fx-text-fill: white; -fx-font-weight: bold; "
                + "-fx-effect: dropshadow(one-pass-box, black, 2, 1.0, 0, 0);");

        Button loginBtn = new Button("Login to System");
        loginBtn.setTranslateY(140);
        loginBtn.setDefaultButton(true);
        loginBtn.setCursor(Cursor.HAND);
        loginBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; "
                + "-fx-font-size: 17px; -fx-font-weight: bold; -fx-background-radius: 25; -fx-padding: 10 28;");
        loginBtn.setOnAction(e -> {
            if ("admin123".equals(passwordField.getText())) {
                messageLabel.setText("Please enter the password!");
                messageLabel.setTextFill(Color.WHITE);
                onLoginSuccess.run();
            } else {
                messageLabel.setText("Incorrect Password! Try again.");
                messageLabel.setTextFill(Color.RED);
                passwordField.clear();
            }
        });

        Button aboutBtn = new Button("About Project");
        aboutBtn.setTranslateY(195);
        aboutBtn.setCursor(Cursor.HAND);
        aboutBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; "
                + "-fx-font-size: 15px; -fx-font-weight: bold; -fx-background-radius: 20; -fx-padding: 9 24;");
        aboutBtn.setOnAction(e -> showAboutDialog());

        Button exitBtn = new Button("Exit");
        exitBtn.setTranslateY(245);
        exitBtn.setCursor(Cursor.HAND);
        String exitNormal = "-fx-background-color: #e74c3c; -fx-text-fill: white; "
                + "-fx-font-size: 14px; -fx-font-weight: bold; -fx-background-radius: 20; -fx-padding: 8 24;";
        String exitHover = "-fx-background-color: #c0392b; -fx-text-fill: white; "
                + "-fx-font-size: 14px; -fx-font-weight: bold; -fx-background-radius: 20; -fx-padding: 8 24;";
        exitBtn.setStyle(exitNormal);
        exitBtn.setOnMouseEntered(e -> exitBtn.setStyle(exitHover));
        exitBtn.setOnMouseExited(e -> exitBtn.setStyle(exitNormal));
        exitBtn.setOnAction(e -> System.exit(0));

        root.getChildren().addAll(passwordField, messageLabel, loginBtn, aboutBtn, exitBtn);
        this.scene = new Scene(root, 620, 620);
    }

    public Scene getScene() {
        return scene;
    }

    public void reset() {
        passwordField.clear();
        messageLabel.setText("Please enter the password!");
        messageLabel.setTextFill(Color.WHITE);
    }

    private void showAboutDialog() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("About Clash-Free Exam Scheduler");
        alert.setHeaderText("DSA Semester Project - Clash-Free Exam Scheduler");
        alert.setContentText(
            "FEATURES:\n"
            + "• Adjacency-List Conflict Graph (built once & reused)\n"
            + "• DSATUR & Welsh-Powell Graph Coloring comparison\n"
            + "• Best-Fit Room Allocation + Multi-Room Splitting\n"
            + "• Independent Schedule Checker (0 clashes, 100% seated)\n"
            + "• Random Data Generator & 3000-Student Benchmark\n\n"
            + "GROUP MEMBERS:\n"
            + "• Muhammad Haseeb Ali Imran (558412)\n"
            + "  Work: Welsh-Powell, Checker, Room Splitting\n"
            + "• Muhammad Bin Shahzad (542809)\n"
            + "  Work: DSATUR, File Input, Graph Building\n\n"
            + "SPECIAL THANKS:\n"
            + "We sincerely thank SIR JAUDAT for his guidance and mentorship.\n"
            + "NUST | DSA Project | 2026"
        );
        alert.showAndWait();
    }
}
