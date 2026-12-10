# Test checklist and results

The project includes `tests/FSKTMGenieChecks.java`, a JDK-only acceptance runner. It writes test records to a temporary directory and does not use the project `data/` folder.

## Executed checks

- **Java compile:** `javac --release 21` compiled the application and acceptance runner successfully.
- **Acceptance runner:** Passed 34 checks covering TXT escaping, salted password storage, valid/invalid login, unique ID/email, reload persistence, user-array capacity, session logout, timetable create/edit/delete/overlap/ownership/reload, announcement search/edit/delete, service search/filter/edit/delete, feedback ownership/reload/admin deletion, and AI fallback logging.
- **Local website/API smoke check:** Home page returned HTTP 200. Registration/login, profile, timetable add/list, overlap rejection, second-user timetable isolation, feedback submission, AI fallback, logout, and protected-page rejection behaved as expected.
- **Administrator API check:** A controlled administrator account could log in, add/edit announcements and services, and review feedback. A student account was denied access to the administrator feedback route.
- **Browser inspection:** The home page and student dashboard rendered; the browser showed no captured console errors. A test form displayed values not entered during this check, so those values were not submitted. The temporary browser tab and local test server were closed. The latest admin feedback delete control was added after this browser check and remains to be visually reviewed.

## Full checklist

| No. | Area | Result | Notes |
|---:|---|---|---|
| 1 | Home page and navigation | PASS, partial | Layout/navigation rendered; official faculty content and photos remain pending team input. |
| 2 | Registration | PASS, partial | Valid account, duplicate ID/email, password confirmation, and hash storage checked; UM membership is not verified. |
| 3 | Login | PASS | Valid and invalid credentials checked. |
| 4 | Dashboard identity | PASS | Browser showed the logged-in test account’s own ID/name/email. |
| 5 | Timetable add/edit/delete/display | PASS, partial | Manager CRUD and website add/list were checked; complete browser edit flow still needs review. |
| 6 | Timetable overlap | PASS | Overlapping entry rejected. |
| 7 | Announcement display/search/filter | PASS | Manager search by title/category/course and website query route exercised. |
| 8 | Administrator permissions | PASS, partial | Admin add/edit and student denial checked; deletion is covered at manager level. |
| 9 | UM Library external link | PENDING | Correct official URL was not supplied. |
| 10 | Faculty floor plan | PENDING | Existing map URL was not supplied. |
| 11 | Campus Services display/search | PASS, partial | Service card rendered; manager search exercised. Verified production records are pending. |
| 12 | Service category filter | PASS, partial | Manager category filter exercised; final browser review remains. |
| 13 | Feedback submission/storage | PASS | Submission, reload, student privacy, and manager deletion checks passed. |
| 14 | Logout/session clearing | PASS | Logout followed by protected request returned unauthorized. |
| 15 | AI conversation | PARTIAL | Fallback path exercised; live model response is untested without provider configuration. |
| 16 | AI API success | BLOCKED BY INPUT | Provider, endpoint, and model have not been selected. |
| 17 | AI fallback | PASS | Missing-config fallback returned successfully. |
| 18 | AI response logging | PASS, partial | Fallback response logging checked; successful external API response logging awaits provider setup. |
| 19 | TXT load/save | PASS | Manager persistence and reload exercised on temporary files. |
| 20 | Restart persistence | PASS | Accounts, timetable, and feedback were reloaded from TXT files. |
| 21 | Invalid input handling | PASS, partial | Duplicate accounts, wrong password, overlap, and malformed record skipping paths exist; full validation matrix remains. |
| 22 | Array capacity | PASS, partial | User array capacity checked; other managers’ capacity edges remain. |
| 23 | Private data access | PASS | Timetable isolation, feedback filtering, and role restrictions checked. |
| 24 | Frontend/backend communication | PASS, partial | Local HTTP login, profile, timetable, feedback, AI fallback, admin routes, and static page load worked. |
| 25 | Scanner assignment requirement | RETAINED, LECTURER CONFIRMATION NEEDED | Scanner menu is included; lecturer has not ruled on whether it is required alongside the website. |

## Not yet tested

- Running the Java project from the team’s Apache NetBeans installation.
- Mobile and tablet responsive layouts.
- Successful AI API response and external response logging.
- The verified UM Library and faculty floor-plan links.
- The final verified faculty photos, service data, and announcement data.
- Full browser UI editing, deletion, and admin forms with the team’s real verified content.
- Class capacity boundaries for every manager and the lecturer’s final Scanner ruling.
- Independent JavaScript syntax check. The shell Node check was blocked by a filesystem `EPERM`; browser execution of the earlier UI build succeeded.
