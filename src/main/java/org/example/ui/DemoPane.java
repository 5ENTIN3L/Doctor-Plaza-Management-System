package org.example.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.example.domain.Patient;
import org.example.service.*;
import org.springframework.context.ApplicationContext;

import java.util.List;

/**
 * Doctors Plaza Demo UI
 * - Receptionist tab: seed, directory, patients, queue, handover, medical records
 * - Admin tab: view audit log and mock approvals (doctor/receptionist) that log actions
 *
 * This is a demo-only UI that calls Spring services directly (no HTTP).
 */
public class DemoPane extends VBox {

    private final RegistryService registryService;
    private final PatientService patientService;
    private final QueueService queueService;
    private final MedicalRecordService medicalRecordService;
    private final AuditLogService auditLogService;

    private final TextArea output = new TextArea();

    public DemoPane(ApplicationContext ctx) {
        this.registryService = ctx.getBean(RegistryService.class);
        this.patientService = ctx.getBean(PatientService.class);
        this.queueService = ctx.getBean(QueueService.class);
        this.medicalRecordService = ctx.getBean(MedicalRecordService.class);
        this.auditLogService = ctx.getBean(AuditLogService.class);

        setSpacing(10);
        setPadding(new Insets(16));

        Label title = new Label("Doctors Plaza — Demo Console");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        TabPane tabs = new TabPane();
        tabs.getTabs().add(createReceptionistTab());
        tabs.getTabs().add(createDoctorTab());
        tabs.getTabs().add(createAdminTab());
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        output.setEditable(false);
        output.setWrapText(true);
        output.setPrefRowCount(10);
        VBox.setVgrow(output, Priority.ALWAYS);

        getChildren().addAll(title, tabs, fancySeparator(), new Label("Output"), output);
        append("Tip: Use Receptionist > Seed and Directory first to see valid IDs.");
    }



    private Tab createReceptionistTab() {
        Tab tab = new Tab("Receptionist");
        VBox root = vbox(12);

        // Section: Seed + Directory
        TitledPane seedDir = new TitledPane();
        seedDir.setText("Seed & Directory");
        HBox seedRow = hbox(8);
        Button seedBtn = new Button("Seed directory");
        seedBtn.setOnAction(e -> {
            try {
                registryService.seedSampleData();
                append("Seeded directory. Doctors=" + registryService.getAllDoctors().size()
                        + ", Receptionists=" + registryService.getAllReceptionists().size());
                auditLogService.log("system", "SEED", "directory", "reseeding sample data");
            } catch (Exception ex) { appendError(ex); }
        });
        Button listIdsBtn = new Button("List directory IDs");
        listIdsBtn.setOnAction(e -> {
            try {
                var docs = registryService.getAllDoctors();
                var recs = registryService.getAllReceptionists();
                append("Doctors:");
                docs.forEach(d -> append(" - id=" + d.getId() + ", name=" + d.getName() + ", spec=" + d.getSpecialization()));
                append("Receptionists:");
                recs.forEach(r -> append(" - id=" + r.getId() + ", name=" + r.getName()));
            } catch (Exception ex) { appendError(ex); }
        });
        seedRow.getChildren().addAll(seedBtn, listIdsBtn);
        seedDir.setContent(wrapBottom(seedRow));

        // Section: Register Patient
        TitledPane register = new TitledPane();
        register.setText("Register Patient");
        VBox regBox = vbox(8);
        TextField fullName = new TextField(); fullName.setPromptText("Full name e.g., John Doe");
        TextField nid = new TextField(); nid.setPromptText("National ID e.g., NID123");
        TextField phone = new TextField(); phone.setPromptText("Phone e.g., 555-0100");
        Button regBtn = new Button("Register patient");
        regBtn.setMaxWidth(Double.MAX_VALUE);
        regBtn.setOnAction(e -> {
            try {
                Patient p = new Patient();
                p.setFullName(trim(fullName.getText()));
                p.setNationalId(trim(nid.getText()));
                p.setPhone(trim(phone.getText()));
                Patient created = patientService.register(p);
                append("Registered patient id=" + created.getId() + ", nid=" + created.getNationalId());
                auditLogService.log("reception", "REGISTER_PATIENT", "patient:" + created.getId(), created.getNationalId());
            } catch (PatientService.DuplicatePatientException dup) {
                append("409 Conflict: " + dup.getMessage());
            } catch (IllegalArgumentException bad) {
                append("400 Bad Request: " + bad.getMessage());
            } catch (Exception ex) { appendError(ex); }
        });
        regBox.getChildren().addAll(fullName, nid, phone, regBtn);
        register.setContent(wrapBottom(regBox));

        // Section: Queue
        TitledPane queue = new TitledPane();
        queue.setText("Queue Operations");
        VBox qBox = vbox(8);
        TextField doctorId = new TextField(); doctorId.setPromptText("doctorId (e.g., 1)");
        TextField receptionistId = new TextField(); receptionistId.setPromptText("receptionistId (e.g., 4)");
        TextField patientNid = new TextField(); patientNid.setPromptText("patientNationalId (e.g., NID123)");
        CheckBox urgent = new CheckBox("Urgent (front of queue)");
        HBox qBtns = hbox(8);
        Button enqueue = new Button("Enqueue");
        enqueue.setOnAction(e -> {
            try {
                Long dId = parseLong(doctorId.getText(), "doctorId");
                Long rId = parseLong(receptionistId.getText(), "receptionistId");
                Patient p = queueService.enqueue(dId, rId, trim(patientNid.getText()), urgent.isSelected());
                append("Enqueued patient id=" + p.getId() + " to doctor=" + dId + (urgent.isSelected()? " (URGENT)":""));
            } catch (QueueService.NotFoundException nf) {
                append("404 Not Found: " + nf.getMessage());
            } catch (QueueService.UnauthorizedException ua) {
                append("403 Forbidden: " + ua.getMessage());
            } catch (Exception ex) { appendError(ex); }
        });
        Button listQ = new Button("List queue");
        listQ.setOnAction(e -> {
            try {
                Long dId = parseLong(doctorId.getText(), "doctorId");
                List<Patient> q = queueService.listQueue(dId);
                StringBuilder sb = new StringBuilder("Queue for doctor ").append(dId).append(": ");
                for (Patient p : q) sb.append("[" + p.getId() + ":" + p.getFullName() + "] ");
                append(sb.toString());
            } catch (QueueService.NotFoundException nf) {
                append("404 Not Found: " + nf.getMessage());
            } catch (Exception ex) { appendError(ex); }
        });
        Button dequeue = new Button("Dequeue");
        dequeue.setOnAction(e -> {
            try {
                Long dId = parseLong(doctorId.getText(), "doctorId");
                Long rId = parseLong(receptionistId.getText(), "receptionistId");
                Patient p = queueService.dequeue(dId, rId);
                append("Dequeued patient id=" + p.getId() + " (" + p.getFullName() + ") from doctor=" + dId);
            } catch (QueueService.NotFoundException nf) {
                append("404 Not Found: " + nf.getMessage());
            } catch (QueueService.UnauthorizedException ua) {
                append("403 Forbidden: " + ua.getMessage());
            } catch (Exception ex) { appendError(ex); }
        });
        qBtns.getChildren().addAll(listQ, enqueue, dequeue);
        qBox.getChildren().addAll(doctorId, receptionistId, patientNid, urgent, qBtns);
        queue.setContent(wrapBottom(qBox));

        // Section: Handover
        TitledPane handover = new TitledPane();
        handover.setText("Receptionist Handover");
        VBox hoBox = vbox(8);
        TextField hoDoctorId = new TextField(); hoDoctorId.setPromptText("doctorId");
        TextField fromRid = new TextField(); fromRid.setPromptText("fromReceptionistId");
        TextField toRid = new TextField(); toRid.setPromptText("toReceptionistId");
        Button hoBtn = new Button("Perform handover");
        hoBtn.setOnAction(e -> {
            try {
                Long dId = parseLong(hoDoctorId.getText(), "doctorId");
                Long from = parseLong(fromRid.getText(), "fromReceptionistId");
                Long to = parseLong(toRid.getText(), "toReceptionistId");
                queueService.handover(dId, from, to);
                append("Handover complete for doctor=" + dId + ": " + from + " -> " + to);
            } catch (QueueService.NotFoundException nf) {
                append("404 Not Found: " + nf.getMessage());
            } catch (QueueService.UnauthorizedException ua) {
                append("403 Forbidden: " + ua.getMessage());
            } catch (Exception ex) { appendError(ex); }
        });
        hoBox.getChildren().addAll(hoDoctorId, fromRid, toRid, hoBtn);
        handover.setContent(wrapBottom(hoBox));

        // Section: Medical Records
        TitledPane records = new TitledPane();
        records.setText("Medical Records");
        VBox mrBox = vbox(8);
        TextField mrPatientId = new TextField(); mrPatientId.setPromptText("patientId");
        TextField mrDoctorId = new TextField(); mrDoctorId.setPromptText("doctorId (author)");
        TextField mrContent = new TextField(); mrContent.setPromptText("content");
        HBox mrBtnsTop = hbox(8);
        Button createRec = new Button("Create record");
        createRec.setOnAction(e -> {
            try {
                Long pId = parseLong(mrPatientId.getText(), "patientId");
                Long dId = parseLong(mrDoctorId.getText(), "doctorId");
                var rec = medicalRecordService.create(pId, dId, trim(mrContent.getText()));
                append("Created record id=" + rec.getId() + " for patient=" + pId + " by doctor=" + dId);
                auditLogService.log("doctor:" + dId, "CREATE_RECORD", "patient:" + pId, "record:" + rec.getId());
            } catch (MedicalRecordService.NotFoundException nf) {
                append("404 Not Found: " + nf.getMessage());
            } catch (Exception ex) { appendError(ex); }
        });
        mrBtnsTop.getChildren().addAll(createRec);
        TextField updRecordId = new TextField(); updRecordId.setPromptText("recordId");
        TextField updDoctorId = new TextField(); updDoctorId.setPromptText("doctorId (must be author)");
        TextField updContent = new TextField(); updContent.setPromptText("new content");
        HBox mrBtnsBottom = hbox(8);
        Button updateRec = new Button("Update record");
        updateRec.setOnAction(e -> {
            try {
                Long rid = parseLong(updRecordId.getText(), "recordId");
                Long dId = parseLong(updDoctorId.getText(), "doctorId");
                var rec = medicalRecordService.update(rid, dId, trim(updContent.getText()));
                append("Updated record id=" + rec.getId() + ". UpdatedAt=" + rec.getUpdatedAt());
                auditLogService.log("doctor:" + dId, "UPDATE_RECORD", "record:" + rid, "");
            } catch (MedicalRecordService.NotFoundException nf) {
                append("404 Not Found: " + nf.getMessage());
            } catch (MedicalRecordService.ForbiddenException fb) {
                append("403 Forbidden: " + fb.getMessage());
            } catch (Exception ex) { appendError(ex); }
        });
        Button listRecs = new Button("List records by patient");
        listRecs.setOnAction(e -> {
            try {
                Long pId = parseLong(mrPatientId.getText(), "patientId");
                var list = medicalRecordService.listByPatient(pId);
                append("Records for patient=" + pId + ": " + list.size());
                for (var rec : list) {
                    append(" - id=" + rec.getId() + ", by doctor=" + rec.getDoctorId() + ", content=\"" + rec.getContent() + "\"");
                }
            } catch (MedicalRecordService.NotFoundException nf) {
                append("404 Not Found: " + nf.getMessage());
            } catch (Exception ex) { appendError(ex); }
        });
        mrBtnsBottom.getChildren().addAll(updateRec, listRecs);
        mrBox.getChildren().addAll(mrPatientId, mrDoctorId, mrContent, mrBtnsTop,
                new Separator(), updRecordId, updDoctorId, updContent, mrBtnsBottom);
        records.setContent(wrapBottom(mrBox));

        root.getChildren().addAll(seedDir, register, queue, handover, records);
        tab.setContent(root);
        return tab;
    }

    private Tab createAdminTab() {
        Tab tab = new Tab("Admin");
        VBox root = vbox(12);

        // Section: Approvals (mock)
        TitledPane approvals = new TitledPane();
        approvals.setText("Approvals (mock for demo)");
        VBox apBox = vbox(8);
        Label info = new Label("This demo does not persist pending approvals. Actions below only log an approval entry.\n"
                + "Future work: add DB + RBAC so only Admin can approve and activate accounts.");
        info.setWrapText(true);
        TextField newDoctorName = new TextField(); newDoctorName.setPromptText("Doctor full name to approve");
        Button approveDoctor = new Button("Approve Doctor");
        approveDoctor.setOnAction(e -> {
            String name = trim(newDoctorName.getText());
            if (name == null || name.isBlank()) { append("Provide a doctor name to approve"); return; }
            auditLogService.log("admin", "APPROVE_DOCTOR", "name:" + name, "dev-mock");
            append("[Admin] Approved doctor (mock): " + name);
        });
        TextField newReceptionistName = new TextField(); newReceptionistName.setPromptText("Receptionist full name to approve");
        Button approveReceptionist = new Button("Approve Receptionist");
        approveReceptionist.setOnAction(e -> {
            String name = trim(newReceptionistName.getText());
            if (name == null || name.isBlank()) { append("Provide a receptionist name to approve"); return; }
            auditLogService.log("admin", "APPROVE_RECEPTIONIST", "name:" + name, "dev-mock");
            append("[Admin] Approved receptionist (mock): " + name);
        });
        apBox.getChildren().addAll(info, newDoctorName, approveDoctor, newReceptionistName, approveReceptionist);
        approvals.setContent(wrapBottom(apBox));

        // Section: Audit Log
        TitledPane audit = new TitledPane();
        audit.setText("Audit Log");
        VBox auditBox = vbox(8);
        Button refresh = new Button("Refresh Audit Log");
        TextArea auditArea = new TextArea();
        auditArea.setEditable(false);
        auditArea.setPrefRowCount(12);
        refresh.setOnAction(e -> {
            try {
                var entries = auditLogService.list();
                StringBuilder sb = new StringBuilder();
                for (var en : entries) {
                    sb.append(en.getTimestamp()).append("  ")
                      .append(en.getUserId()).append("  ")
                      .append(en.getActionType()).append("  ")
                      .append(en.getTargetId()).append("  ")
                      .append(en.getDetails() == null ? "" : en.getDetails())
                      .append("\n");
                }
                auditArea.setText(sb.toString());
                append("[Admin] Loaded " + entries.size() + " audit entries");
            } catch (Exception ex) { appendError(ex); }
        });
        auditBox.getChildren().addAll(refresh, auditArea);
        audit.setContent(wrapBottom(auditBox));

        root.getChildren().addAll(approvals, audit);
        tab.setContent(root);
        return tab;
    }

    private Tab createDoctorTab() {
        Tab tab = new Tab("Doctor");
        VBox root = vbox(12);

        // Section: Doctor Info
        TitledPane infoPane = new TitledPane();
        infoPane.setText("Doctor Information");
        TextField doctorIdField = new TextField();
        doctorIdField.setPromptText("Your doctor ID (e.g., 1)");
        Button getInfoBtn = new Button("Get My Info");
        getInfoBtn.setOnAction(e -> {
            try {
                Long doctorId = parseLong(doctorIdField.getText(), "doctorId");
                var doctor = registryService.getDoctorById(doctorId);
                if (doctor != null) {
                    append("Doctor Info: id=" + doctor.getId() +
                            ", name=" + doctor.getName() +
                            ", specialization=" + doctor.getSpecialization());
                } else {
                    append("Doctor not found with id=" + doctorId);
                }
            } catch (Exception ex) { appendError(ex); }
        });
        infoPane.setContent(wrapBottom(vbox(8, doctorIdField, getInfoBtn)));

        // Section: Medical Records
        TitledPane recordsPane = new TitledPane();
        recordsPane.setText("Medical Records");
        VBox recordsBox = vbox(8);

        // Create Record
        TextField patientIdField = new TextField();
        patientIdField.setPromptText("Patient ID");
        TextField contentField = new TextField();
        contentField.setPromptText("Record content");
        Button createRecordBtn = new Button("Create Record");
        createRecordBtn.setOnAction(e -> {
            try {
                Long doctorId = parseLong(doctorIdField.getText(), "doctorId");
                Long patientId = parseLong(patientIdField.getText(), "patientId");
                String content = trim(contentField.getText());

                if (content == null || content.isBlank()) {
                    append("Content cannot be empty");
                    return;
                }

                var record = medicalRecordService.create(patientId, doctorId, content);
                append("Created record id=" + record.getId() +
                        " for patient=" + patientId +
                        ", content='" + record.getContent() + "'");
                auditLogService.log("doctor:" + doctorId, "CREATE_RECORD",
                        "patient:" + patientId, "record:" + record.getId());
            } catch (MedicalRecordService.NotFoundException nf) {
                append("404 Not Found: " + nf.getMessage());
            } catch (Exception ex) { appendError(ex); }
        });

        // List Records
        Button listRecordsBtn = new Button("List Patient Records");
        listRecordsBtn.setOnAction(e -> {
            try {
                Long patientId = parseLong(patientIdField.getText(), "patientId");
                var records = medicalRecordService.listByPatient(patientId);
                append("Records for patient=" + patientId + ": " + records.size());
                for (var rec : records) {
                    append(" - id=" + rec.getId() +
                            ", doctor=" + rec.getDoctorId() +
                            ", content='" + rec.getContent() + "'");
                }
            } catch (MedicalRecordService.NotFoundException nf) {
                append("404 Not Found: " + nf.getMessage());
            } catch (Exception ex) { appendError(ex); }
        });

        // Update Record
        TextField recordIdField = new TextField();
        recordIdField.setPromptText("Record ID to update");
        TextField updatedContentField = new TextField();
        updatedContentField.setPromptText("Updated content");
        Button updateRecordBtn = new Button("Update Record");
        updateRecordBtn.setOnAction(e -> {
            try {
                Long doctorId = parseLong(doctorIdField.getText(), "doctorId");
                Long recordId = parseLong(recordIdField.getText(), "recordId");
                String content = trim(updatedContentField.getText());

                if (content == null || content.isBlank()) {
                    append("Content cannot be empty");
                    return;
                }

                var record = medicalRecordService.update(recordId, doctorId, content);
                append("Updated record id=" + record.getId() +
                        ", new content='" + record.getContent() + "'");
                auditLogService.log("doctor:" + doctorId, "UPDATE_RECORD",
                        "record:" + recordId, "");
            } catch (MedicalRecordService.NotFoundException nf) {
                append("404 Not Found: " + nf.getMessage());
            } catch (MedicalRecordService.ForbiddenException fb) {
                append("403 Forbidden: " + fb.getMessage());
            } catch (Exception ex) { appendError(ex); }
        });

        recordsBox.getChildren().addAll(
                patientIdField,
                hbox(8, createRecordBtn, listRecordsBtn),
                new Separator(),
                recordIdField,
                updatedContentField,
                updateRecordBtn
        );
        recordsPane.setContent(wrapBottom(recordsBox));

        // Section: Patient Queue
        TitledPane queuePane = new TitledPane();
        queuePane.setText("Patient Queue");
        VBox queueBox = vbox(8);

        Button viewQueueBtn = new Button("View My Queue");
        viewQueueBtn.setOnAction(e -> {
            try {
                Long doctorId = parseLong(doctorIdField.getText(), "doctorId");
                var queue = queueService.listQueue(doctorId);
                append("Your patient queue (" + queue.size() + "):");
                for (Patient p : queue) {
                    append(" - id=" + p.getId() + ", name=" + p.getFullName());
                }
            } catch (QueueService.NotFoundException nf) {
                append("404 Not Found: " + nf.getMessage());
            } catch (Exception ex) { appendError(ex); }
        });

        Button nextPatientBtn = new Button("Next Patient");
        nextPatientBtn.setOnAction(e -> {
            try {
                Long doctorId = parseLong(doctorIdField.getText(), "doctorId");
                Patient p = queueService.dequeue(doctorId, doctorId); // Using doctorId as both params for demo
                if (p != null) {
                    append("Next patient: id=" + p.getId() + ", name=" + p.getFullName());
                } else {
                    append("No patients in your queue");
                }
            } catch (QueueService.NotFoundException nf) {
                append("404 Not Found: " + nf.getMessage());
            } catch (QueueService.UnauthorizedException ua) {
                append("403 Forbidden: " + ua.getMessage());
            } catch (Exception ex) { appendError(ex); }
        });

        queueBox.getChildren().addAll(viewQueueBtn, nextPatientBtn);
        queuePane.setContent(wrapBottom(queueBox));

        root.getChildren().addAll(infoPane, recordsPane, queuePane);
        tab.setContent(root);
        return tab;
    }

    // Helper method to create VBox with children
    private VBox vbox(double spacing, Node... children) {
        VBox v = vbox(spacing);
        v.getChildren().addAll(children);
        return v;
    }

    // Helpers and styling
    // Add this method to DemoPane
    private HBox hbox(double spacing, Node... children) {
        HBox h = hbox(spacing);
        h.getChildren().addAll(children);
        return h;
    }
    private VBox vbox(double spacing) {
        VBox v = new VBox(spacing);
        v.setPadding(new Insets(10));
        v.setStyle("-fx-background-color: linear-gradient(to bottom,#ffffff,#f6f8fb); -fx-background-radius: 6; -fx-border-color: #d0d7de; -fx-border-radius: 6;");
        return v;
    }
    private HBox hbox(double spacing) {
        HBox h = new HBox(spacing);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }
    private Node fancySeparator() {
        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: #d0d7de;");
        return sep;
    }
    private BorderPane wrapBottom(Node content) {
        BorderPane bp = new BorderPane();
        bp.setCenter(content);
        BorderPane.setMargin(content, new Insets(6));
        return bp;
    }
    private String trim(String s) { return s == null ? null : s.trim(); }

    private Long parseLong(String text, String field) {
        if (text == null || text.isBlank()) throw new IllegalArgumentException(field + " is required");
        return Long.parseLong(text.trim());
    }

    private void append(String msg) { output.appendText(msg + "\n"); }
    private void appendError(Exception ex) { output.appendText("ERROR: " + ex.getClass().getSimpleName() + ": " + ex.getMessage() + "\n"); }
}
