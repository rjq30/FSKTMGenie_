# FSKTMGenie – Campus Service Assistant

This is the approved project workspace for the FSKTMGenie university assignment.

## Current decisions

- Retain the Scanner menu so the project continues to account for the assignment requirement.
- Use Java 21 and standard JDK APIs as the working plan, subject to lecturer compatibility.
- Keep AI provider details configurable. No provider or endpoint has been selected yet.
- Store persistent records in TXT files and use ordinary Java arrays with a separate counter in each record manager. The campus service array grows when more records are added.
- Students create their own project accounts. The application stores only accounts submitted through sign-up; it does not require or include a full university student roster. Campus service search requires an active login.
- Use verified faculty information supplied by the project team. No official facility information or external resource URL is assumed here.

## Project layout

- `src/` – Java application classes, suitable for an Apache NetBeans Java Application project.
- `web/` – HTML, CSS, and JavaScript frontend assets.
- `data/` – local TXT data files and configuration. Keep API credentials out of version control.
- `docs/` – architecture, setup, test, and team documentation.
- `tests/` – JDK-only acceptance checks.

## Run

On Windows, double-click `run-web.bat` to compile the current Java sources and start the website. This avoids running an older compiled backend after source changes. Stop any existing FSKTMGenie server first.

Use Apache NetBeans' Java project option for existing sources and select this folder's `src/` directory. Set the project JDK to Java 21 if the lecturer approves it. Run `fskmgenie.Main` for the retained Scanner menu. Add `--web` as a program argument to start the browser app at `http://localhost:8080`.

The application expects to run with this folder as its working directory so that `data/` and `web/` resolve correctly. Missing TXT files are created on first save.

To provision a project administrator from the local console, run `fskmgenie.Main` with the program argument `--provision-admin`. Do not expose that local console to students.

## Implemented foundation

- Self-service account registration/login using salted PBKDF2 password hashes; there is no preloaded student roster.
- Fixed-array managers and TXT persistence for accounts, timetable entries, announcements, services, locations, and feedback.
- Scanner flows for registration, login, timetable, services, announcements, feedback, AI fallback/API access, and logout.
- Website routes for login, authenticated service search, announcements, per-user timetable CRUD, feedback, AI, and administrator announcement/service/feedback actions.
- One-screen login/sign-up home. Student accounts receive the student dashboard and navigation. Administrator accounts open a separate admin workspace with Overview, Campus Services, Announcements, and Feedback pages.
- Administrator Campus Services supports uploading PNG, JPG, and WebP photos from the computer (up to 5 MB); uploaded files are stored in `web/assets/images/services/` and automatically linked to the service being added or edited after its required details are filled in.
- Student Campus Services displays published services as photo tiles; selecting a tile opens a full details view with the saved location, hours, contact, and notes.

The implementation still needs team-provided photos, verified faculty records, floor-plan and library URLs, the selected AI API configuration, and final lecturer confirmation of technology restrictions. See `docs/IMPLEMENTATION_STATUS.md` and `docs/NETBEANS_SETUP.md`.

## Run the acceptance checks

From this folder, compile the source and acceptance runner with Java 21, then run `fskmgenie.FSKTMGenieChecks`. The checks use temporary data files and do not populate the project’s live `data/` folder. See `docs/TEST_RESULTS.md` for the checks completed so far and the items that still need team inputs.

```powershell
javac --release 21 -d check-classes src\fskmgenie\*.java tests\FSKTMGenieChecks.java
java -cp check-classes fskmgenie.FSKTMGenieChecks
```

## Outstanding inputs

- Lecturer confirmation of Java 21, JDK `HttpServer`, and the allowed password hashing/API response parsing approach.
- AI provider and endpoint.
- Verified faculty introduction, facility records, photographs, floor-plan URL, and UM Library past-year-question URL.
- Submission deadline, marking rubric, and team member names/skills.
