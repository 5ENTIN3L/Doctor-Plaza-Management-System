# Doctors Plaza — Run & Verify (Windows)

A minimal demo that combines JavaFX (desktop window) with Spring Boot (HTTP API) in a single process. JavaFX shows a small window titled "Doctors Plaza" while the API is available on http://localhost:8080.

This project uses in‑memory storage suitable for a quick local demo:
- Directory: Doctors, Receptionists, and their assignments (auto‑seeded at startup)
- Patients: register with unique nationalId
- Queues: per‑doctor queues; only assigned receptionists can enqueue/dequeue
- Medical Records: create, update (only by author doctor), list by patient

## Prerequisites
- OS: Windows 10/11
- JDK: Java 17 or newer (Spring Boot 3.3.x compatible). Recommended: Temurin 17 or 21.
- PowerShell and Internet access (Gradle will download dependencies).

Verify Java version:

```powershell
java -version
```

You should see major version 17 (or 21+). If not, install a compatible JDK and ensure it's first on PATH.

## Build
From the project root (folder containing `gradlew.bat`):

```powershell
./gradlew clean build
```

The first build may take a few minutes to download dependencies.

## Run (JavaFX + Spring Boot together)

```powershell
./gradlew run
```

What you should see:
- A JavaFX window appears titled "Doctors Plaza".
- The embedded Spring Boot server starts on port 8080.
- The Demo Console provides tabs:
  - Receptionist: seed & directory, register patients, manage queues (urgent & handover), medical records.
  - Admin: view audit logs and perform mock approvals for doctors/receptionists (logged only; future RBAC/DB will enforce this).
  All actions run directly in the UI (no command line needed).

Stop the app by closing the JavaFX window or pressing Ctrl+C in the terminal.

## Quick Verification
Use PowerShell’s Invoke-RestMethod to call the HTTP endpoints.

- Health check:

```powershell
Invoke-RestMethod http://localhost:8080/health
# Expected: "OK"
```

- List doctors (auto‑seeded):

```powershell
Invoke-RestMethod http://localhost:8080/api/doctors | ConvertTo-Json -Depth 4
```

- List receptionists:

```powershell
Invoke-RestMethod http://localhost:8080/api/receptionists | ConvertTo-Json -Depth 4
```

- Doctors for a receptionist (replace 4 with an actual ID from the previous output):

```powershell
Invoke-RestMethod http://localhost:8080/api/receptionists/4/doctors | ConvertTo-Json -Depth 4
```

### Patients
- Register a patient (nationalId must be unique):

```powershell
$body = @{ fullName = 'John Doe'; nationalId = 'NID123'; phone = '555-0100' } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/patients -Body $body -ContentType 'application/json' | ConvertTo-Json -Depth 4
```

Note the returned `id` — you’ll need it for medical records.

### Queue operations (per doctor)
- Enqueue a patient for a doctor (replace IDs accordingly):

```powershell
$body = @{ receptionistId = 4; patientNationalId = 'NID123' } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/queues/1/enqueue -Body $body -ContentType 'application/json' | ConvertTo-Json -Depth 4
```

- Urgent enqueue (priority: puts the patient at the front of the queue):

```powershell
$body = @{ receptionistId = 4; patientNationalId = 'NID123'; urgent = $true } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/queues/1/enqueue -Body $body -ContentType 'application/json' | ConvertTo-Json -Depth 4
```

- List queue:

```powershell
Invoke-RestMethod http://localhost:8080/api/queues/1 | ConvertTo-Json -Depth 4
```

- Dequeue:

```powershell
$body = @{ receptionistId = 4 } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/queues/1/dequeue -Body $body -ContentType 'application/json' | ConvertTo-Json -Depth 4
```

If the receptionist isn’t assigned to that doctor, or if a handover lock is set to a different receptionist, you’ll get 403 Forbidden.

- Receptionist handover (transfer active control of a doctor’s queue):

```powershell
$body = @{ fromReceptionistId = 4; toReceptionistId = 5 } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/queues/1/handover -Body $body -ContentType 'application/json'
```

- View audit log (development):

```powershell
Invoke-RestMethod http://localhost:8080/api/audit | ConvertTo-Json -Depth 4
```

### Medical Records
- Create a record (use a valid patientId from registration and a valid doctorId from the directory):

```powershell
$body = @{ patientId = 1001; doctorId = 1; content = 'Initial consult note' } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/records -Body $body -ContentType 'application/json' | ConvertTo-Json -Depth 4
```

- Update a record (only the authoring doctor can update):

```powershell
$body = @{ doctorId = 1; content = 'Updated note' } | ConvertTo-Json
Invoke-RestMethod -Method Put -Uri http://localhost:8080/api/records/5001 -Body $body -ContentType 'application/json' | ConvertTo-Json -Depth 4
```

- List records by patient:

```powershell
Invoke-RestMethod http://localhost:8080/api/patients/1001/records | ConvertTo-Json -Depth 4
```

### Reseed the directory (doctors/receptionists/assignments)

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/seed
```

## Project Plan
For the full detailed plan and roadmap, see docs/PROJECT_PLAN.md.

## Notes
- The app uses in‑memory services; data resets when the app restarts.
- JavaFX dependencies are configured with Windows classifiers. Running on macOS/Linux would require updating `build.gradle` to the appropriate JavaFX classifiers (e.g., `:mac` or `:linux`).
- Main class: `org.example.MainApp` (launches JavaFX and Spring Boot). If running from an IDE, set this as your run configuration.

## Troubleshooting
- Port 8080 in use: Close the other service or change port via `src/main/resources/application.properties`:

```
server.port=9090
```

- JavaFX errors at runtime: Ensure you are on Windows and using the included Gradle run task. If running from IntelliJ, use the Gradle `run` task or an Application configuration with main class `org.example.MainApp`.

- Wrong Java version: Install JDK 17+ and make sure `java -version` shows the correct one.

## Stop
- Close the JavaFX window or press Ctrl+C in the terminal where `./gradlew run` is executing.

## Multi‑Computer Setup (Server, Receptionist PC, Doctor PC)
You can run the HTTP API on one computer (Server) and access it from other computers on the same network (e.g., a Receptionist PC and a Doctor PC). There are two common ways to do this with this project:

1) Preferred: Run “Server only” on the central machine, and use REST from other machines
- On the Server machine:
  - Find the machine’s IP address (PowerShell):
    - ipconfig
    - Note your IPv4 Address, e.g., 192.168.1.50
  - Optionally set the server port/address (edit src\main\resources\application.properties):
    - server.port=8080
    - server.address=0.0.0.0   # bind on all interfaces so other PCs can reach it
  - Start the server (no JavaFX window):
    - ./gradlew runServer
  - Ensure Windows Defender Firewall allows inbound TCP on your chosen port (default 8080). You may need to create an inbound rule for java.exe or the port.
- From any other PC on the same LAN (Receptionist/Doctor PCs), call the API using the Server’s IP:
  - Health:
    - Invoke-RestMethod http://192.168.1.50:8080/health
  - Directory (doctors, receptionists):
    - Invoke-RestMethod http://192.168.1.50:8080/api/doctors | ConvertTo-Json -Depth 4
    - Invoke-RestMethod http://192.168.1.50:8080/api/receptionists | ConvertTo-Json -Depth 4
  - Patients, Queues, Medical Records: use the same commands from the Quick Verification section but replace localhost with the Server IP.

2) Simple demo: Keep the current combined app on each PC, but point them to the central API
- Run the server on the central machine (./gradlew runServer as above).
- You can still open the JavaFX window locally on any machine (./gradlew run) just for demo visuals; it does not communicate yet. The networked operations are all via the REST endpoints to the Server IP.

Notes and recommendations for production‑like multi‑role usage
- Identity & authorization: Today, receptionistId/doctorId are supplied in request bodies for authorization checks. Across computers, you should add real authentication (e.g., Spring Security with JWT or session cookies) so identities are enforced and not spoofable.
- Persistence: Replace in‑memory services with a database (e.g., PostgreSQL) so data survives restarts and can be shared by all clients.
- Dedicated clients: Build separate JavaFX (or web) clients for receptionists and doctors that call the server API over the network. This repository currently provides the server API and a minimal JavaFX window for local demo only.
- CORS: A permissive CORS configuration is included for /api/** and /health so browser‑based clients from other origins can call the API during development. Tighten this for production.

Quick checklist to get multiple PCs talking
- Start the server on the central machine: ./gradlew runServer
- Confirm it’s reachable locally: Invoke-RestMethod http://localhost:8080/health
- Find the server IP: ipconfig (e.g., 192.168.1.50)
- From another PC: Invoke-RestMethod http://192.168.1.50:8080/health
  - If this fails, check firewall rules on the server box and verify you’re on the same network/VLAN.


## Security (RBAC demo)
This repo now secures HTTP endpoints using Spring Security with in‑memory users and Basic Auth. The in‑app Demo Console keeps working locally because it calls services directly; security applies to HTTP clients (other PCs, curl, Postman, etc.).

Users (username / password) and roles:
- admin / admin123 — ADMIN
- rec1 / rec123 — RECEPTIONIST
- rec2 / rec223 — RECEPTIONIST
- doc1 / doc123 — DOCTOR

Endpoint access summary:
- Public: GET /health
- Admin only: /api/audit/**
- Receptionist or Admin: /api/seed, /api/patients/**, /api/queues/**
- Doctor or Admin: /api/records/**
- Any authenticated: GET /api/doctors, GET /api/receptionists, GET /api/receptionists/{id}/doctors

PowerShell examples (Client PC):
- Set credential prompt for receptionist:
```
$cred = Get-Credential -UserName rec1 -Message "Enter password for rec1"
```
- List doctors (any authenticated):
```
Invoke-RestMethod -Credential $cred http://SERVER_IP:8080/api/doctors | ConvertTo-Json -Depth 4
```
- Register a patient (receptionist/admin):
```
$body = @{ fullName = 'Jane Roe'; nationalId = 'NID999'; phone = '555-0111' } | ConvertTo-Json
Invoke-RestMethod -Credential $cred -Method Post -Uri http://SERVER_IP:8080/api/patients -Body $body -ContentType 'application/json' | ConvertTo-Json -Depth 4
```
- Enqueue (receptionist/admin):
```
$enq = @{ receptionistId = 4; patientNationalId = 'NID999' } | ConvertTo-Json
Invoke-RestMethod -Credential $cred -Method Post -Uri http://SERVER_IP:8080/api/queues/1/enqueue -Body $enq -ContentType 'application/json' | ConvertTo-Json -Depth 4
```

Linux (curl) examples:
- Doctors (any authenticated):
```
curl -u rec1:rec123 http://SERVER_IP:8080/api/doctors
```
- Create record (doctor/admin):
```
curl -u doc1:doc123 -H 'Content-Type: application/json' -d '{"patientId":1001,"doctorId":1,"content":"note"}' http://SERVER_IP:8080/api/records
```

Notes:
- Replace SERVER_IP with your server address (e.g., 192.168.100.22).
- This is a demo RBAC: credentials are in-memory and reset on restart. For production, switch to a database, hash passwords, and use per-user identities instead of passing ids in request bodies.
