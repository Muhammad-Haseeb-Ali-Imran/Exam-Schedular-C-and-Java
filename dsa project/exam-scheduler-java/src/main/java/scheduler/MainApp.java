package scheduler;

import javafx.application.Application;
import javafx.stage.Stage;
import scheduler.ui.DashboardView;
import scheduler.ui.LoginView;

/**
 * Main Application Entry Point for the Clash-Free Exam Scheduler (JavaFX).
 */
public class MainApp extends Application {

    private LoginView loginView;
    private DashboardView dashboardView;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        dashboardView = new DashboardView(primaryStage, () -> {
            loginView.reset();
            primaryStage.setScene(loginView.getScene());
            primaryStage.setWidth(620);
            primaryStage.setHeight(620);
            primaryStage.centerOnScreen();
        });

        loginView = new LoginView(() -> {
            primaryStage.setScene(dashboardView.getScene());
            primaryStage.setWidth(1040);
            primaryStage.setHeight(740);
            primaryStage.centerOnScreen();
        });

        primaryStage.setTitle("Exam Scheduler Clash Free! (DSATUR & Welsh-Powell)");
        primaryStage.setScene(loginView.getScene());
        primaryStage.setResizable(true);
        primaryStage.show();
    }
}
