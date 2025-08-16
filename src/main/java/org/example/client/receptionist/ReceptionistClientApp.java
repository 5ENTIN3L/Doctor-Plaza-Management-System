package org.example.client.receptionist;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.springframework.http.*;
import java.util.Base64;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

public class ReceptionistClientApp extends Application {

    private final RestTemplate http = new RestTemplate();

    @Override
    public void start(Stage stage) {
        TextField server = new TextField("http://localhost:8080");
        server.setPromptText("Server base URL e.g., http://10.66.46.28:8080");
        TextField user = new TextField("rec1");
        PasswordField pass = new PasswordField(); pass.setText("rec123");

        TextArea out = new TextArea(); out.setEditable(false); out.setPrefRowCount(12);

        // Register patient fields
        TextField fullName = new TextField("Client Net Test");
        TextField nid = new TextField("NIDC777");
        TextField phone = new TextField("555-0777");

        Button listDoctors = new Button("List Doctors");
        listDoctors.setOnAction(e -> {
            try {
                ResponseEntity<String> resp = exchange(server.getText() + "/api/doctors", HttpMethod.GET, user.getText(), pass.getText(), null);
                out.appendText(resp.getBody() + "\n");
            } catch (Exception ex) { appendError(out, ex); }
        });

        Button registerPatient = new Button("Register Patient");
        registerPatient.setOnAction(e -> {
            try {
                String body = String.format("{\"fullName\":\"%s\",\"nationalId\":\"%s\",\"phone\":\"%s\"}",
                        fullName.getText(), nid.getText(), phone.getText());
                ResponseEntity<String> resp = exchange(server.getText() + "/api/patients", HttpMethod.POST, user.getText(), pass.getText(), body);
                out.appendText(resp.getBody() + "\n");
            } catch (HttpStatusCodeException he) {
                out.appendText("HTTP " + he.getStatusCode().value() + ": " + he.getResponseBodyAsString() + "\n");
            } catch (Exception ex) { appendError(out, ex); }
        });

        GridPane grid = new GridPane(); grid.setHgap(8); grid.setVgap(8);
        int r=0;
        grid.add(new Label("Server URL"), 0, r); grid.add(server, 1, r++);
        grid.add(new Label("Username"), 0, r); grid.add(user, 1, r++);
        grid.add(new Label("Password"), 0, r); grid.add(pass, 1, r++);
        grid.add(new Separator(), 0, r++, 2, 1);
        grid.add(listDoctors, 1, r++);
        grid.add(new Separator(), 0, r++, 2, 1);
        grid.add(new Label("Register Patient"), 0, r++);
        grid.add(new Label("Full Name"), 0, r); grid.add(fullName, 1, r++);
        grid.add(new Label("National ID"), 0, r); grid.add(nid, 1, r++);
        grid.add(new Label("Phone"), 0, r); grid.add(phone, 1, r++);
        grid.add(registerPatient, 1, r++);

        VBox root = new VBox(10, new Label("Receptionist Client"), grid, new Label("Output"), out);
        VBox.setVgrow(out, Priority.ALWAYS);
        root.setPadding(new Insets(12));

        stage.setTitle("Receptionist Client");
        stage.setScene(new Scene(root, 700, 600));
        stage.show();
    }

    private ResponseEntity<String> exchange(String url, HttpMethod method, String username, String password, String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Basic " + Base64.getEncoder().encodeToString((username + ":" + password).getBytes()));
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = body == null ? new HttpEntity<>(headers) : new HttpEntity<>(body, headers);
        return http.exchange(url, method, entity, String.class);
    }

    private void appendError(TextArea out, Exception ex) {
        out.appendText("ERROR: " + ex.getClass().getSimpleName() + ": " + ex.getMessage() + "\n");
    }

    public static void main(String[] args) { launch(args); }
}
