# Implementation status and remaining inputs

## Working assumptions

- The Scanner menu remains included until the lecturer explicitly waives it.
- Java 21 and the JDK `HttpServer` are the current implementation target, subject to lecturer confirmation.
- The website server binds to the local machine and serves the static frontend and API from one Java process.
- Students self-register. `students.txt` stores only accounts created through the project registration form; no complete university roster is required or imported. Campus service search is available after sign-in, and the service API checks the session independently of the browser UI.
- The signed-out home contains only login/sign-up. Student accounts use the student dashboard and navigation. Administrator accounts use a separate workspace with overview, campus-service management, announcements, and feedback pages.
- AI configuration is a generic OpenAI-compatible chat-completions endpoint. The project has not selected a provider.
- The team will use only verified faculty content. No placeholder facility, official URL, or opening hour is represented as fact.

## Inputs still needed

1. Lecturer confirmation of Java 21, JDK `HttpServer`, and the PBKDF2/AI parsing approach.
2. AI provider, API endpoint, and model that satisfy the assignment and budget.
3. Official faculty introduction and actual faculty photographs.
4. Team-verified services, locations, restrictions, hours, and contact details.
5. Existing floor-plan URL and official UM Library past-year-question URL.
6. Submission date, marking rubric, team member names, and skill preferences.
7. Team-selected SDG and explanation.

## Current functional limits

- No official resources or service records ship with the project; these files start absent and the UI explains that details are pending verification.
- The AI uses team-verified service records, location notes, and announcements as context. Live replies require the team to select a provider and fill `apiUrl`, `model`, and `apiKey` in local `data/config.txt`. Without configuration, the UI explains that setup is required.
- Students can add, edit, and delete their timetable entries. The timetable page displays a weekly calendar grid with days as columns and half-hour time slots as rows; each class is placed in its scheduled day and time.
- Admin web controls can add, edit, and delete announcements and services; review and delete submitted feedback. An admin response feature is not included.
- Student profile editing and student feedback history are not included.
- The browser client supports timetable create/list/edit/delete in the weekly calendar view. Java API and manager operations were exercised; the team should review event readability and horizontal scrolling on smaller screens.
- Resources links to the supplied UM Library website and embeds the supplied FSKTM floor-plan site. The embedded plan offers a top-down 2D camera mode; it is remotely hosted and must be switched to that mode in the embedded controls.

Do not describe pending inputs or limits as completed functionality in the final submission.
