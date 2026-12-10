package fskmgenie;

import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.Scanner;

/** Loads shared services, then starts the Scanner menu, website, or admin setup. */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        Path data = Path.of("data");
        FileManager files = new FileManager();
        UserManager users = new UserManager(500, files, new PasswordHasher(), data.resolve("students.txt"));
        TimetableManager timetable = new TimetableManager(1000, files, data.resolve("timetable.txt"));
        AnnouncementManager announcements = new AnnouncementManager(500, files, data.resolve("announcements.txt"));
        CampusServiceManager services = new CampusServiceManager(500, files, data.resolve("services.txt"));
        MapLocationManager locations = new MapLocationManager(500, files, data.resolve("map_locations.txt"));
        FeedbackManager feedback = new FeedbackManager(1000, files, data.resolve("feedback.txt"));
        SessionManager sessions = new SessionManager();
        AIHelper ai = new AIHelper(data.resolve("config.txt"), data.resolve("ai_log.txt"), 15000);

        try {
            users.load();
            timetable.load();
            announcements.load();
            services.load();
            locations.load();
            feedback.load();

            if (args.length > 0 && args[0].equalsIgnoreCase("--provision-admin")) {
                provisionAdmin(users);
            } else if (args.length > 0 && args[0].equalsIgnoreCase("--web")) {
                WebsiteServer site = new WebsiteServer(8080, Path.of("web"), users, sessions,
                        services, announcements, locations, feedback, timetable, ai);
                site.start();
            } else {
                runConsole(users, sessions, timetable, announcements, services, locations, feedback, ai);
            }
        } catch (Exception ex) {
            System.err.println("Could not start FSKTMGenie: " + ex.getMessage());
        }
    }

    private static void runConsole(UserManager users, SessionManager sessions, TimetableManager timetable,
            AnnouncementManager announcements, CampusServiceManager services, MapLocationManager locations,
            FeedbackManager feedback, AIHelper ai) {
        try (Scanner input = new Scanner(System.in)) {
            boolean running = true;
            while (running) {
                User current = sessions.getCurrentUser();
                System.out.println("\nFSKTMGenie - Campus Service Assistant");
                if (current == null) {
                    System.out.println("1. Register  2. Login  0. Exit");
                } else {
                    System.out.println("Signed in: " + current.getFullName()
                            + " | 1. Timetable  2. Services  3. Announcements"
                            + "  4. Feedback  5. Ask AI  6. Logout  0. Exit");
                }
                System.out.print("Select: ");
                String choice = input.nextLine().trim();
                try {
                    if (current == null) {
                        switch (choice) {
                            case "1":
                                register(input, users);
                                break;
                            case "2":
                                login(input, users, sessions);
                                break;
                            case "0":
                                running = false;
                                break;
                            default:
                                System.out.println("Choose one of the listed options.");
                        }
                    } else {
                        switch (choice) {
                            case "1":
                                timetableMenu(input, current, timetable);
                                break;
                            case "2":
                                showServices(services);
                                break;
                            case "3":
                                showAnnouncements(announcements);
                                break;
                            case "4":
                                submitFeedback(input, current, feedback);
                                break;
                            case "5":
                                System.out.print("Question: ");
                                String prompt = input.nextLine();
                                System.out.println(ai.ask(prompt, verifiedKnowledge(services, announcements, locations)));
                                break;
                            case "6":
                                sessions.logout();
                                System.out.println("Logged out.");
                                break;
                            case "0":
                                running = false;
                                break;
                            default:
                                System.out.println("Choose one of the listed options.");
                        }
                    }
                } catch (Exception ex) {
                    System.out.println("Could not complete that action: " + ex.getMessage());
                }
            }
        }
    }

    private static void register(Scanner input, UserManager users) throws Exception {
        System.out.print("Student ID: ");
        String id = input.nextLine();
        System.out.print("Full name: ");
        String name = input.nextLine();
        System.out.print("UM student email: ");
        String email = input.nextLine();
        System.out.print("Password (8+ characters): ");
        String password = input.nextLine();
        System.out.print("Confirm password: ");
        String confirm = input.nextLine();
        if (!password.equals(confirm)) throw new IllegalArgumentException("Passwords do not match");
        users.register(id, name, email, password);
        System.out.println("Account registered. You can now log in.");
    }

    private static void provisionAdmin(UserManager users) throws Exception {
        try (Scanner input = new Scanner(System.in)) {
            System.out.println("Create a controlled administrator account.");
            System.out.print("Admin ID: ");
            String id = input.nextLine();
            System.out.print("Full name: ");
            String name = input.nextLine();
            System.out.print("Email: ");
            String email = input.nextLine();
            System.out.print("Password (8+ characters): ");
            String password = input.nextLine();
            users.provisionAdmin(id, name, email, password);
            System.out.println("Administrator provisioned. Do not share the credentials.");
        }
    }

    private static void login(Scanner input, UserManager users, SessionManager sessions)
            throws GeneralSecurityException {
        System.out.print("Student ID or email: ");
        String id = input.nextLine();
        System.out.print("Password: ");
        User user = users.login(id, input.nextLine());
        if (user == null) {
            System.out.println("The supplied credentials were not recognized.");
        } else {
            sessions.login(user);
            System.out.println("Welcome, " + user.getFullName() + ".");
        }
    }

    private static void timetableMenu(Scanner input, User user, TimetableManager manager) throws Exception {
        System.out.println("1. View  2. Add  3. Edit  4. Delete");
        String action = input.nextLine().trim();
        if (action.equals("1")) {
            TimetableEntry[] entries = manager.forStudent(user.getStudentId());
            if (entries.length == 0) System.out.println("No saved classes.");
            for (TimetableEntry entry : entries) {
                System.out.println(entry.getId() + " | " + entry.getDay() + " " + entry.getStartTime()
                        + "-" + entry.getEndTime() + " | " + entry.getCourseName() + " ("
                        + entry.getCourseCode() + ") | " + entry.getVenue());
            }
        } else if (action.equals("2") || action.equals("3")) {
            String id = "";
            if (action.equals("3")) {
                System.out.print("Entry ID: ");
                id = input.nextLine();
            }
            System.out.print("Course name: ");
            String name = input.nextLine();
            System.out.print("Course code: ");
            String code = input.nextLine();
            System.out.print("Day (Monday-Sunday): ");
            String day = input.nextLine();
            System.out.print("Start time (HH:mm): ");
            String start = input.nextLine();
            System.out.print("End time (HH:mm): ");
            String end = input.nextLine();
            System.out.print("Venue: ");
            String venue = input.nextLine();
            System.out.print("Lecturer (optional): ");
            String lecturer = input.nextLine();
            if (action.equals("2")) {
                manager.add(user.getStudentId(), name, code, day, start, end, venue, lecturer);
                System.out.println("Class saved.");
            } else {
                manager.update(id, user.getStudentId(), name, code, day, start, end, venue, lecturer);
                System.out.println("Class updated.");
            }
        } else if (action.equals("4")) {
            System.out.print("Entry ID: ");
            manager.delete(input.nextLine(), user.getStudentId());
            System.out.println("Class deleted.");
        }
    }

    private static void showServices(CampusServiceManager manager) {
        CampusService[] all = manager.all();
        if (all.length == 0) {
            System.out.println("No verified service information has been added yet.");
            return;
        }
        for (CampusService service : all) {
            System.out.println(service.getName() + " [" + service.getCategory() + "] - "
                    + service.getDescription() + " (" + service.getBlock() + ", floor " + service.getFloor() + ")");
        }
    }

    private static void showAnnouncements(AnnouncementManager manager) {
        Announcement[] all = manager.allNewestFirst();
        if (all.length == 0) {
            System.out.println("No announcements have been added yet.");
            return;
        }
        for (Announcement announcement : all) {
            System.out.println(announcement.getPublicationDate() + " | " + announcement.getCategory()
                    + " | " + announcement.getTitle() + "\n" + announcement.getContent());
        }
    }

    private static String verifiedKnowledge(CampusServiceManager services, AnnouncementManager announcements,
            MapLocationManager locations) {
        StringBuilder context = new StringBuilder();
        for (CampusService service : services.all()) {
            context.append("Service: ").append(service.getName()).append("; category: ")
                    .append(service.getCategory()).append("; description: ").append(service.getDescription())
                    .append("; block: ").append(service.getBlock()).append("; floor: ").append(service.getFloor())
                    .append("; hours: ").append(service.getHours()).append(".\n");
        }
        for (MapLocation location : locations.search("")) {
            context.append("Location: ").append(location.getName()).append("; block: ").append(location.getBlock())
                    .append("; floor: ").append(location.getFloor()).append("; description: ")
                    .append(location.getDescription()).append(".\n");
        }
        for (Announcement announcement : announcements.allNewestFirst()) {
            context.append("Announcement: ").append(announcement.getTitle()).append("; category: ")
                    .append(announcement.getCategory()).append("; date: ").append(announcement.getPublicationDate())
                    .append("; content: ").append(announcement.getContent()).append(".\n");
        }
        return context.toString();
    }

    private static void submitFeedback(Scanner input, User user, FeedbackManager manager) throws Exception {
        System.out.print("Category: ");
        String category = input.nextLine();
        System.out.print("Subject: ");
        String subject = input.nextLine();
        System.out.print("Message: ");
        String message = input.nextLine();
        manager.submit(user.getStudentId(), category, subject, message);
        System.out.println("Feedback submitted.");
    }
}
