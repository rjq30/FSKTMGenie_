# Implemented architecture

## Runtime

`Main` loads each TXT file through its record manager. With no argument it starts the Scanner menu. With `--web` it starts the JDK `HttpServer` on `127.0.0.1:8080`, serving `web/` and `/api/` from the same process. With `--provision-admin` it interactively provisions a controlled administrator account. The website uses URL-encoded form fields and JSON responses; no third-party Java framework or JSON package is used.

Run from the project folder so relative `data/` and `web/` paths resolve. The API protects personalized requests with an HTTP-only, SameSite cookie. Timetable operations verify the active user's ID before reading, updating, or deleting entries. Administrative routes require an `Admin` account.

## Java class specifications

All classes are in package `fskmgenie`. Getters/setters are limited to fields that need mutation; identifiers and immutable records use final fields.

| Class | Purpose / attributes | Constructor and main methods | Dependencies / arrays |
|---|---|---|---|
| `User` | Abstract shared account; ID, name, email, password hash and salt | Protected constructor; accessors; `getRole()` | Parent of `Student`/`Admin`; no arrays |
| `Student` | Student role | `Student(id,name,email,hash,salt)`; `getRole()` | Extends `User` |
| `Admin` | Controlled administrator role | `Admin(id,name,email,hash,salt)`; `getRole()` | Extends `User` |
| `PasswordHasher` | Salt creation and PBKDF2 hash verification | No-argument constructor; `createSalt()`, `hash(password,salt)`, `verify(...)` | JDK security APIs; no record array |
| `UserManager` | Registration, login, lookup, persistence, controlled admin provisioning | Constructor `(capacity, files, hasher, file)`; `load`, `register`, `login`, `findById`, `provisionAdmin`, `save` | Owns `User[] users`, `int userCount`; uses `FileManager`, `PasswordHasher` |
| `SessionManager` | Browser token sessions and one local console session | No-argument constructor; `createSession`, `getUser`, `endSession`, console login/logout methods | Owns parallel `String[] tokens`, `int tokenCount`, `User[] users`, `int sessionUserCount` |
| `TimetableEntry` | One student-owned class and overlap logic | Constructor with 9 fields; `setTimes`, `overlaps`, accessors | No arrays |
| `TimetableManager` | Timetable load/save and CRUD | Constructor `(capacity, files, file)`; `load`, `add`, `update`, `delete`, `forStudent` | Owns `TimetableEntry[] entries`, `int entryCount`; uses `FileManager` |
| `Announcement` | Announcement record | Constructor with 6 fields; field accessors/mutators | No arrays |
| `AnnouncementManager` | Announcement persistence, search/filter, newest-first ordering, CRUD | Constructor `(capacity, files, file)`; `load`, `search`, `allNewestFirst`, `add`, `update`, `delete` | Owns `Announcement[] items`, `int count`; uses `FileManager` |
| `CampusService` | Facility/service record | Constructor with 10 fields; field accessors/mutators | No arrays |
| `CampusServiceManager` | Service persistence, search, and CRUD | Constructor `(capacity, files, file)`; `load`, `search`, `all`, `add`, `update`, `delete` | Owns growable ordinary `CampusService[] services`, `int serviceCount`; doubles array capacity as needed; uses `FileManager` |
| `MapLocation` | Project-maintained location details | Constructor with 7 fields; accessors | No arrays |
| `MapLocationManager` | Verified location load, search, and add | Constructor `(capacity, files, file)`; `load`, `search`, `add` | Owns `MapLocation[] locations`, `int locationCount`; uses `FileManager` |
| `Feedback` | One feedback record | Constructor with 6 fields; accessors | No arrays |
| `FeedbackManager` | Feedback persistence, student filtering, and admin review | Constructor `(capacity, files, file)`; `load`, `submit`, `forStudent`, `allForAdmin` | Owns `Feedback[] feedbackItems`, `int feedbackCount`; uses `FileManager` |
| `FileManager` | UTF-8 TXT line reading and atomic replacement writes | No-argument constructor; `readLines(path,destination)`, `writeLines(path,records,count)` | No persistent record array; caller provides destination array and counter |
| `RecordCodec` | Escaped `|` record serialization | Static `encode(fields)`, `decode(line,expectedFields)` | No arrays retained |
| `FormData` | URL-encoded HTTP request parsing | Static `parse(body)`, `get(name)` | Owns request-only `String[] names`, `int nameCount`, `String[] values`, `int valueCount` |
| `AIHelper` | Configurable AI HTTP call, reply extraction, fallback, response log | Constructor `(configFile,logFile,timeout)`; `ask(prompt)` and `ask(prompt,verifiedKnowledge)` | Uses `HttpURLConnection`; wraps failures in `AIServiceException` before returning a fallback; no record array |
| `AIServiceException` | AI configuration/service failure type | Constructors `(message)` and `(message,cause)` | Used as a typed exception where callers need one |
| `WebsiteServer` | Static frontend and browser API routes | Constructor receives managers; `start`, `stop` | Uses JDK `HttpServer`; accesses manager APIs, never owns records |
| `Main` | Loads managers and starts Scanner, website, or admin provisioning | Private constructor; `main(args)` plus private menu helpers | Constructs all managers and passes shared instances to runtime |

## Array ownership and counters

| Owner | Array | Counter | Add/delete rule |
|---|---|---|---|
| `UserManager` | `User[] users` | `userCount` | Add at counter then increment; account deletion is not currently exposed |
| `TimetableManager` | `TimetableEntry[] entries` | `entryCount` | Append after capacity/conflict/validation checks; delete by shifting left, null last slot, decrement |
| `AnnouncementManager` | `Announcement[] items` | `count` | Append, or shift on delete; restore in-memory value if atomic file save fails |
| `CampusServiceManager` | `CampusService[] services` | `serviceCount` | Append/update; shift on delete; restore if save fails |
| `MapLocationManager` | `MapLocation[] locations` | `locationCount` | Append after capacity check |
| `FeedbackManager` | `Feedback[] feedbackItems` | `feedbackCount` | Append after capacity check; student queries filter by account ID |
| `SessionManager` | `String[] tokens`; `User[] users` | `tokenCount`; `sessionUserCount` | Add matching token/user at same slot; shift both arrays on logout; counters remain equal |
| `FormData` | `String[] names`; `String[] values` | `nameCount`; `valueCount` | Temporary parsed form values; counters remain equal and are bounded independently from record managers |

Initial capacities configured in `Main`: 500 accounts; 1,000 timetable entries; 500 announcements; 500 services (the service array doubles automatically as needed); 500 map locations; 1,000 feedback records; 1,000 session tokens and 1,000 session users; 40 parsed request names and 40 request values.

Each persistent manager searches only indexes below its counter. `FileManager` writes to a sibling temporary file and then replaces the target, so an interrupted write does not ordinarily truncate the previous file. Temporary response/result arrays are sized to the number of returned records; they are not alternate owners of persistent records.

## UML class diagram

```mermaid
classDiagram
  class User { <<abstract>>; studentId; fullName; email; passwordHash; salt; getRole() }
  class Student
  class Admin
  User <|-- Student
  User <|-- Admin
  UserManager --> User
  UserManager --> FileManager
  UserManager --> PasswordHasher
  SessionManager --> User
  TimetableManager --> TimetableEntry
  TimetableManager --> FileManager
  AnnouncementManager --> Announcement
  AnnouncementManager --> FileManager
  CampusServiceManager --> CampusService
  CampusServiceManager --> FileManager
  MapLocationManager --> MapLocation
  MapLocationManager --> FileManager
  FeedbackManager --> Feedback
  FeedbackManager --> FileManager
  AIHelper --> AIServiceException
  WebsiteServer --> UserManager
  WebsiteServer --> SessionManager
  WebsiteServer --> TimetableManager
  WebsiteServer --> AnnouncementManager
  WebsiteServer --> CampusServiceManager
  WebsiteServer --> MapLocationManager
  WebsiteServer --> FeedbackManager
  WebsiteServer --> AIHelper
  Main --> WebsiteServer
```

The Scanner menu is implemented by private methods in `Main`, so it is not a separate UML class.

## Suggested four-person ownership

This is a proposal because team names and skills were not supplied.

| Member | Java/frontend work | Shared files and integration |
|---|---|---|
| 1 | Account pages; `User`, `Student`, `Admin`, `PasswordHasher`, `UserManager`, `SessionManager` | Account data and registration/login review; integrate browser authentication with Member 4 |
| 2 | Timetable UI; `TimetableEntry`, `TimetableManager`; Scanner timetable actions | `timetable.txt`; verify ownership, overlap, and persistence behavior |
| 3 | Services/announcements UI; `CampusService*`, `MapLocation*`, `Announcement*` managers | `services.txt`, `map_locations.txt`, `announcements.txt`; collect only verified content |
| 4 | Feedback and chatbot UI; `Feedback*`, `AIHelper`, `WebsiteServer`, `FileManager`, `RecordCodec`, `FormData`, `Main` | `feedback.txt`, AI configuration/logging, route integration, deployment guide |

All members should take part in integration, debugging, documentation, and presentation. Rebalance the assignments to fit actual skills.
