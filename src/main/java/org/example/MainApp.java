package org.example;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.example.ui.DemoPane;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

public class MainApp extends Application {

    private ConfigurableApplicationContext springContext;

    @Override
    public void init() {
        springContext = SpringApplication.run(org.example.SpringBootApp.class);
    }

    @Override
    public void start(Stage stage) {
        DemoPane root = new DemoPane(springContext);
        Scene scene = new Scene(root, 780, 720);
        stage.setScene(scene);
        stage.setTitle("Doctors Plaza");
        stage.show();
    }

    @Override
    public void stop() {
        springContext.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
