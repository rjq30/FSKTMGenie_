# Java class specifications

This list describes the classes that are actually in `src/fskmgenie/`. Constructor and method signatures are shown in Java form; manager arrays are identified explicitly. `User` is the base class for the two roles. Team member labels match the proposed division in `ARCHITECTURE.md` and should be reassigned to the real team.

## Accounts and sessions

### `User` — Member 1

- **Purpose:** Shared account data and role contract.
- **Fields:** `private final String studentId`; `private String fullName`, `email`, `passwordHash`, `salt`.
- **Constructor:** `protected User(String studentId, String fullName, String email, String passwordHash, String salt)`.
- **Methods:** `public abstract String getRole()`; getters for each field; setters for `fullName`, `email`, `passwordHash`, and `salt`.
- **Dependencies/arrays:** Parent of `Student` and `Admin`; no array ownership.

### `Student` — Member 1

- **Purpose:** Student role object.
- **Fields:** Inherits `User`; no additional fields.
- **Constructor:** `public Student(String studentId, String fullName, String email, String passwordHash, String salt)`.
- **Methods:** `public String getRole()` returns `STUDENT`.
- **Dependencies/arrays:** Extends `User`; no array ownership.

### `Admin` — Member 1

- **Purpose:** Controlled administrator role object.
- **Fields:** Inherits `User`; no additional fields.
- **Constructor:** `public Admin(String studentId, String fullName, String email, String passwordHash, String salt)`.
- **Methods:** `public String getRole()` returns `ADMIN`.
- **Dependencies/arrays:** Extends `User`; provisioned through local `--provision-admin` mode, never public registration.

### `PasswordHasher` — Member 1

- **Purpose:** Create random salt, PBKDF2 hash, and verify a password.
- **Fields:** `private static final int ITERATIONS`, `KEY_BITS`; `private final SecureRandom random`.
- **Constructor:** Public implicit no-argument constructor.
- **Methods:** `public String createSalt()`; `public String hash(String password, String salt) throws GeneralSecurityException`; `public boolean verify(String password, String salt, String expectedHash) throws GeneralSecurityException`.
- **Dependencies/arrays:** JDK security classes; temporary `byte[]` values only, no record array.

### `UserManager` — Member 1

- **Purpose:** Account loading, registration, login, lookup, admin provisioning, and save.
- **Fields:** `private final User[] users`; `private int userCount`; `private final FileManager files`; `private final PasswordHasher hasher`; `private final Path file`.
- **Constructor:** `public UserManager(int capacity, FileManager files, PasswordHasher hasher, Path file)`.
- **Methods:** `load(): void throws IOException`; `register(String id, String name, String email, String password): Student throws GeneralSecurityException, IOException`; `login(String idOrEmail, String password): User throws GeneralSecurityException`; `findById(String id): User`; `provisionAdmin(String id, String name, String email, String password): void throws GeneralSecurityException, IOException`; `save(): void throws IOException`; `getUserCount(): int`.
- **Dependencies/arrays:** Sole owner of `User[] users` and `userCount`; uses `FileManager`, `PasswordHasher`, `RecordCodec`; persists accounts in `students.txt`.

### `SessionManager` — Member 1

- **Purpose:** Browser session lookup/logout and one Scanner session.
- **Fields:** `private final String[] tokens`; `private final User[] users`; `private int tokenCount`; `private int sessionUserCount`; `private User consoleUser`.
- **Constructor:** Public implicit no-argument constructor.
- **Methods:** `createSession(User): String`; `getUser(String token): User`; `endSession(String token): void`; `login(User): void`; `logout(): void`; `getCurrentUser(): User`; `isLoggedIn(): boolean`; `isAdmin(): boolean`.
- **Dependencies/arrays:** Owns parallel token/user arrays, with separate counters that remain equal; token generation uses `UUID`.

## Student records

### `TimetableEntry` — Member 2

- **Purpose:** One student's course entry and time-overlap rule.
- **Fields:** `private final String id`, `studentId`; mutable `String courseName`, `courseCode`, `day`, `startTime`, `endTime`, `venue`, `lecturer`.
- **Constructor:** `public TimetableEntry(String id, String studentId, String courseName, String courseCode, String day, String startTime, String endTime, String venue, String lecturer)`.
- **Methods:** `setTimes(String start, String end): void`; `overlaps(TimetableEntry other): boolean`; getters for all fields; setters for course name/code, day, venue, lecturer.
- **Dependencies/arrays:** Uses `LocalTime`; no array ownership.

### `TimetableManager` — Member 2

- **Purpose:** Timetable loading, persistence, student filtering, CRUD, conflict detection.
- **Fields:** `private final TimetableEntry[] entries`; `private int entryCount`; `private final FileManager files`; `private final Path file`.
- **Constructor:** `public TimetableManager(int capacity, FileManager files, Path file)`.
- **Methods:** `load(): void throws IOException`; `add(String studentId, String name, String code, String day, String start, String end, String venue, String lecturer): String throws IOException`; `update(String id, String studentId, String name, String code, String day, String start, String end, String venue, String lecturer): void throws IOException`; `delete(String id, String studentId): void throws IOException`; `forStudent(String studentId): TimetableEntry[]`; `getEntryCount(): int`.
- **Dependencies/arrays:** Owns `TimetableEntry[] entries` and `entryCount`; uses `FileManager` and `RecordCodec`; `timetable.txt`.

### `Announcement` — Member 3

- **Purpose:** General or course announcement record.
- **Fields:** `private final String id`; mutable `String title`, `content`, `publicationDate`, `category`, `courseCode`.
- **Constructor:** `public Announcement(String id, String title, String content, String date, String category, String courseCode)`.
- **Methods:** Getters for all fields; setters for title, content, publication date, category, course code.
- **Dependencies/arrays:** No array ownership.

### `AnnouncementManager` — Member 3

- **Purpose:** Announcement storage, newest-first output, title/category/course search, and CRUD.
- **Fields:** `private final Announcement[] items`; `private int count`; `private final FileManager files`; `private final Path file`.
- **Constructor:** `public AnnouncementManager(int capacity, FileManager files, Path file)`.
- **Methods:** `load(): void throws IOException`; `allNewestFirst(): Announcement[]`; `search(String title, String category, String course): Announcement[]`; `add(String title, String body, String category, String course): void throws IOException`; `update(String id, String title, String body, String category, String course): void throws IOException`; `delete(String id): void throws IOException`.
- **Dependencies/arrays:** Owns `Announcement[] items` and `count`; uses `FileManager`, `RecordCodec`, `LocalDate`; `announcements.txt`.

### `CampusService` — Member 3

- **Purpose:** One service/facility listing.
- **Fields:** `private final String id`; mutable `String name`, `category`, `description`, `block`, `floor`, `hours`, `contact`, `imagePath`, `notes`.
- **Constructor:** `public CampusService(String id, String name, String category, String description, String block, String floor, String hours, String contact, String imagePath, String notes)`.
- **Methods:** Getters for all fields; setters for name, category, description. Other optional fields are supplied when constructing an updated object.
- **Dependencies/arrays:** No array ownership.

### `CampusServiceManager` — Member 3

- **Purpose:** Service loading, persistence, search/filter, and CRUD.
- **Fields:** `private CampusService[] services`; `private int serviceCount`; `private final FileManager files`; `private final Path file`.
- **Constructor:** `public CampusServiceManager(int capacity, FileManager files, Path file)`.
- **Methods:** `load(): void throws IOException`; `search(String name, String category): CampusService[]`; `all(): CampusService[]`; `add(CampusService service): void throws IOException`; `update(CampusService service): void throws IOException`; `delete(String id): void throws IOException`.
- **Dependencies/arrays:** Owns a growable ordinary `CampusService[] services` and separate `serviceCount`; doubles capacity as needed; uses `FileManager`, `RecordCodec`; `services.txt`.

### `MapLocation` — Member 3

- **Purpose:** Team-verified project-maintained location details.
- **Fields:** `private final String id`, `name`, `block`, `floor`, `description`, `hours`, `contact`.
- **Constructor:** `public MapLocation(String id, String name, String block, String floor, String description, String hours, String contact)`.
- **Methods:** Getters for all fields.
- **Dependencies/arrays:** No array ownership.

### `MapLocationManager` — Member 3

- **Purpose:** Load, search, and add verified local location notes.
- **Fields:** `private final MapLocation[] locations`; `private int locationCount`; `private final FileManager files`; `private final Path file`.
- **Constructor:** `public MapLocationManager(int capacity, FileManager files, Path file)`.
- **Methods:** `load(): void throws IOException`; `search(String query): MapLocation[]`; `add(MapLocation location): void throws IOException`.
- **Dependencies/arrays:** Owns `MapLocation[] locations` and `locationCount`; uses `FileManager`, `RecordCodec`; `map_locations.txt`.

### `Feedback` — Member 4

- **Purpose:** One student-submitted feedback record.
- **Fields:** `private final String id`, `studentId`, `category`, `subject`, `message`, `submissionDate`.
- **Constructor:** `public Feedback(String id, String studentId, String category, String subject, String message, String submissionDate)`.
- **Methods:** Getters for all fields.
- **Dependencies/arrays:** No array ownership.

### `FeedbackManager` — Member 4

- **Purpose:** Persist submissions, return a student's records, and provide admin review data.
- **Fields:** `private final Feedback[] feedbackItems`; `private int feedbackCount`; `private final FileManager files`; `private final Path file`.
- **Constructor:** `public FeedbackManager(int capacity, FileManager files, Path file)`.
- **Methods:** `load(): void throws IOException`; `submit(String studentId, String category, String subject, String message): void throws IOException`; `forStudent(String studentId): Feedback[]`; `allForAdmin(): Feedback[]`; `delete(String id): void throws IOException`.
- **Dependencies/arrays:** Owns `Feedback[] feedbackItems` and `feedbackCount`; uses `FileManager`, `RecordCodec`, `LocalDateTime`; `feedback.txt`.

## Shared infrastructure

### `FileManager` — Member 4

- **Purpose:** UTF-8 line input and atomic file replacement output.
- **Fields:** None.
- **Constructor:** Public implicit no-argument constructor.
- **Methods:** `readLines(Path file, String[] destination): int throws IOException`; `writeLines(Path file, String[] records, int count): void throws IOException`.
- **Dependencies/arrays:** Uses `Files`, `BufferedReader`, `BufferedWriter`; caller owns each supplied array and tracks its count.

### `RecordCodec` — Member 4

- **Purpose:** Encode/decode escaped `|` delimited fields.
- **Fields:** None; private constructor prevents instances.
- **Constructor:** `private RecordCodec()`.
- **Methods:** `public static String encode(String[] fields)`; `public static String[] decode(String row, int expectedFields)`.
- **Dependencies/arrays:** No retained arrays; creates a temporary field array with exactly `expectedFields` slots.

### `FormData` — Member 4

- **Purpose:** Parse URL-encoded request values without a map.
- **Fields:** `private final String[] names`, `values`; `private int nameCount`, `valueCount`.
- **Constructor:** Package-private implicit no-argument constructor.
- **Methods:** `static FormData parse(String body)`; package-private `String get(String name)`.
- **Dependencies/arrays:** Request-only arrays of 40 entries each; counters are separate and kept equal.

### `AIHelper` — Member 4

- **Purpose:** Configurable OpenAI-compatible API request, reply extraction, fallback, and response logging.
- **Fields:** `private final Path configFile`, `logFile`; `private final int timeoutMillis`.
- **Constructor:** `public AIHelper(Path configFile, Path logFile, int timeoutMillis)`.
- **Methods:** `public String ask(String prompt)`; `public String ask(String prompt, String verifiedKnowledge)`; private `configValue`, `appendLog`, `extractContent`, `jsonEscape`, `fallback` helpers.
- **Dependencies/arrays:** `HttpURLConnection`, `AIServiceException`, `RecordCodec`; reads `config.txt`, appends `ai_log.txt`; no record array.

### `AIServiceException` — Member 4

- **Purpose:** Wrap an AI service failure before the helper returns its fallback.
- **Fields:** Inherits exception message/cause; no additional fields.
- **Constructors:** `public AIServiceException(String message)`; `public AIServiceException(String message, Throwable cause)`.
- **Dependencies/arrays:** Extends `Exception`; used by `AIHelper`.

### `WebsiteServer` — Member 4

- **Purpose:** Serve static website files and route browser HTTP requests to managers.
- **Fields:** `private final int port`; `private final Path webRoot`; references to `UserManager`, `SessionManager`, `CampusServiceManager`, `AnnouncementManager`, `FeedbackManager`, `TimetableManager`, and `AIHelper`; private `HttpServer server`, `ExecutorService executor`.
- **Constructor:** `public WebsiteServer(int port, Path webRoot, UserManager users, SessionManager sessions, CampusServiceManager services, AnnouncementManager announcements, MapLocationManager locations, FeedbackManager feedback, TimetableManager timetable, AIHelper ai)`.
- **Methods:** `start(): void throws IOException`; `stop(): void`; `api(HttpExchange): void throws IOException`; `authorized(HttpExchange): User throws IOException`; `authorizedAdmin(HttpExchange): User throws IOException`; `cookie(HttpExchange, String): String`; `query(HttpExchange, String): String`; `verifiedKnowledge(): String`; `staticFile(HttpExchange): void throws IOException`; `send(HttpExchange, int, String): void throws IOException`; `json(String): String`.
- **Dependencies/arrays:** Uses JDK `HttpServer`; accesses the account, session, timetable, announcement, service, map-location, feedback, and AI managers; owns no record arrays.

### `Main` — Shared integration

- **Purpose:** Construct shared managers, load data, then start Scanner, web, or admin-provisioning mode.
- **Fields:** None.
- **Constructor:** `private Main()`.
- **Methods:** `public static void main(String[] args)`; `private static void runConsole(UserManager, SessionManager, TimetableManager, AnnouncementManager, CampusServiceManager, MapLocationManager, FeedbackManager, AIHelper)`; `register(Scanner, UserManager): void throws Exception`; `provisionAdmin(UserManager): void throws Exception`; `login(Scanner, UserManager, SessionManager): void throws GeneralSecurityException`; `timetableMenu(Scanner, User, TimetableManager): void throws Exception`; `showServices(CampusServiceManager): void`; `showAnnouncements(AnnouncementManager): void`; `verifiedKnowledge(CampusServiceManager, AnnouncementManager, MapLocationManager): String`; `submitFeedback(Scanner, User, FeedbackManager): void throws Exception`.
- **Dependencies/arrays:** Creates managers and passes the same instances to the chosen UI. Scanner actions are helper methods rather than a separate `ConsoleMenu` class.
