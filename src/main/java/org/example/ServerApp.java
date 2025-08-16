package org.example;

import org.springframework.boot.SpringApplication;

/**
 * Starts only the Spring Boot HTTP server (no JavaFX UI).
 * Use this on the central machine when running a multi-computer setup.
 */
public class ServerApp {
    public static void main(String[] args) {
        SpringApplication.run(SpringBootApp.class, args);
    }
}
