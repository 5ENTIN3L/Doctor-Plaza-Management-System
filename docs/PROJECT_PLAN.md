Doctor’s Plaza Management System – Detailed Project Plan & Documentation

1. Introduction
A newly established Doctor’s Plaza houses multiple independent doctors of various specializations under one roof. Each doctor operates with their own receptionist and maintains their own patient queue, but all share a centralized patient database for streamlined access and coordination.
Current market solutions target either single-doctor clinics or large hospitals, neither of which fit the operational model of a multi-specialist plaza. This system is designed to bridge that gap by combining shared infrastructure with individual workflow autonomy.

1.1 Problem Statement
Existing systems fail to address the following needs:
- Multiple Independent Queues – One per doctor, managed separately.
- Real-Time Queue Updates – Immediate reflection of queue changes across all connected devices.
- Priority Handling – Urgent cases moved up automatically without disrupting the workflow.
- Receptionist Shift Handover – Seamless queue and task transfers between receptionists.
- Multi-Doctor Collaboration – Simultaneous viewing and note-taking on a single patient case without overwriting records.
- Role-Specific Access – Strict data access controls to maintain patient privacy and regulatory compliance.

1.2 Objectives
The system aims to:
- Provide an intuitive, role-based desktop platform for doctors, receptionists, and administrators.
- Ensure centralized yet secure patient record management.
- Maintain privacy boundaries (e.g., receptionists cannot view medical history, doctors cannot see unrelated patient files).
- Deliver plaza-specific operational features to improve efficiency and patient care.
- Ensure the solution is scalable, secure, and maintainable.

2. Competitive Advantage (USP)
- Multi-Specialist Plaza Support – Individual doctor queues while sharing the same patient registry.
- Real-Time Notifications – Instant internal updates via WebSockets and optional SMS/email for patients.
- Priority Queueing – Automatic urgent case handling based on flagging criteria.
- Secure Multi-Doctor Collaboration – Access-controlled case-sharing with append-only linked notes.
- Receptionist Handover Mode – Controlled transfer of active queues and tasks without workflow disruption.
- Full Role-Based Access Control (RBAC) – Enforces permissions at feature and data level.

3. Functional Requirements (summary vs current demo)
- User Authentication (All): Planned (future). Demo: IDs supplied in requests (dev only).
- Register Patient (Receptionist): Implemented (unique nationalId).
- Manage Queue (Receptionist): Implemented per doctor; urgent enqueue supported; handover lock supported.
- Real-Time Notifications: Planned (future WebSockets), not implemented.
- Priority Queue: Implemented via urgent flag (front of queue).
- View Patient History (Doctor): Implemented basic list by patient (no RBAC yet).
- Add/Edit Medical Notes (Doctor): Implemented append and author-only edit.
- Multi-Doctor Collaboration: Planned.
- Receptionist Handover Mode: Implemented minimal in-memory lock and transfer endpoint.
- Audit Logging: Implemented minimal in-memory audit entries and /api/audit endpoint.
- Admin Dashboard: Planned.

4. Non-Functional Requirements (intent)
- Performance: Target <1s for queue updates (future WebSockets). Current demo is REST-only.
- Security: RBAC, TLS, hashed passwords (future). Current demo is dev-mode only.
- Compliance: HIPAA/GDPR-aligned design (future with RBAC & audit persistence).
- Scalability: PostgreSQL-backed multi-plaza (future). Current is in-memory.
- Usability: JavaFX desktop clients per role (future dedicated clients).
- Availability: Local caching (future).

5. System Architecture
Client: JavaFX desktop application (Gradle).  
Server: Spring Boot backend (business logic, future RBAC, DB).  
Database: PostgreSQL (planned). Current: in-memory services.  
Networking: HTTPS REST API (future TLS) and WebSocket (planned) for real-time updates.

Architecture Flow:
[JavaFX Client] ⇄ [Spring Boot Server] ⇄ [PostgreSQL]
Internal sync: WebSocket (planned)  
External communication: HTTPS REST API with JSON

6. Database Design (planned schema)
- Users(user_id, username, password_hash, role, status, created_at)
- Roles(role_id, role_name, permissions)
- Doctors(doctor_id, name, specialization, plaza_id)
- Receptionists(receptionist_id, name, plaza_id)
- Doctor_Receptionist_Assignments(assignment_id, doctor_id, receptionist_id)
- Patients(patient_id, name, dob, contact_info, registration_date, plaza_id)
- Medical_Records(record_id, patient_id, doctor_id, date, notes, created_by, editable_by)
- Collaboration_Cases(case_id, patient_id, primary_doctor_id, invited_doctor_id, status)
- Queues(queue_id, doctor_id, patient_id, priority_level, queued_at)
- Audit_Log(log_id, user_id, action_type, target_id, timestamp, ip_address)

7. Development Plan
7.1 Team Roles
- Project Lead / Backend Architect: Server setup, RBAC, API design, DB schema.
- Frontend Developer: JavaFX UI, role dashboards.
- Backend Developer (Logic): Queue logic, handover, priority, collaboration.
- Database Engineer: Schema, constraints, indexing, uniqueness.
- QA & Integration: Testing, builds, deployment scripts.

7.2 Development Stages
- Planning → Backend Setup → Database Setup → Frontend Prototypes → Core Features → Unique Features → Security & RBAC → Testing → Deployment.

8. Testing Strategy
- Unit: Queue logic, handover checks, patient uniqueness, author-only edit.
- Integration: Client-server sync, handover transitions, (future) collaboration.
- Performance: Queue under load (future WebSocket tests).
- Security: AuthZ bypass attempts (once RBAC added).
- Usability: Sessions with non-technical staff.
- Disaster Recovery: Backup/restore (after DB added).

9. Conclusion
This project targets multi-specialist plazas. The current demo implements core flows (patients, queues with priority, handover lock, medical records with author-only updates) and minimal audit logging. Future work adds RBAC, database persistence, and real-time sync. This document will evolve as those capabilities are added.
