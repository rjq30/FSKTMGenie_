package fskmgenie;

import java.nio.file.Files;
import java.nio.file.Path;

/** JDK-only acceptance checks; run with assertions enabled or rely on the explicit check method. */
public final class FSKTMGenieChecks {
    private static int checks;
    private FSKTMGenieChecks() { }

    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("fskmgenie-checks-");
        FileManager files = new FileManager();
        checkCodec();

        UserManager users = new UserManager(3, files, new PasswordHasher(), root.resolve("students.txt"));
        Student first = users.register("S001", "Sample One", "one@example.edu", "StrongPass1");
        check(users.login("S001", "StrongPass1") != null, "valid login");
        check(users.login("S001", "wrong-password") == null, "invalid login rejected");
        check(!Files.readString(root.resolve("students.txt")).contains("StrongPass1"), "password not stored as plain text");
        expectIllegal(() -> users.register("S001", "Duplicate", "two@example.edu", "StrongPass1"), "duplicate student ID rejected");
        expectIllegal(() -> users.register("S002", "Duplicate", "one@example.edu", "StrongPass1"), "duplicate email rejected");
        UserManager reloadedUsers = new UserManager(3, files, new PasswordHasher(), root.resolve("students.txt"));
        reloadedUsers.load(); check(reloadedUsers.login("one@example.edu", "StrongPass1") != null, "account reload after restart");
        check(users.register("S003", "Sample Three", "three@example.edu", "StrongPass1") != null, "second available account slot");
        check(users.register("S004", "Sample Four", "four@example.edu", "StrongPass1") != null, "last available account slot");
        expectIllegalState(() -> users.register("S005", "At Capacity", "five@example.edu", "StrongPass1"), "account array capacity enforced");

        SessionManager sessions = new SessionManager(); String token = sessions.createSession(first);
        check(sessions.getUser(token) == first, "session resolves account"); sessions.endSession(token);
        check(sessions.getUser(token) == null, "logout clears browser session");

        TimetableManager timetable = new TimetableManager(4, files, root.resolve("timetable.txt"));
        String entryId = timetable.add("S001", "Sample Course", "CS1000", "Monday", "09:00", "10:00", "Student-entered venue", "");
        expectIllegal(() -> timetable.add("S001", "Overlap", "CS1001", "Monday", "09:30", "10:30", "Another venue", ""), "overlap rejected");
        timetable.add("S002", "Other Student Course", "CS2000", "Monday", "09:30", "10:30", "Another venue", "");
        check(timetable.forStudent("S001").length == 1, "student sees only own timetable");
        timetable.update(entryId, "S001", "Edited Course", "CS1000", "Monday", "10:00", "11:00", "Room entered by student", "Lecturer");
        check(timetable.forStudent("S001")[0].getCourseName().equals("Edited Course"), "timetable edit");
        expectIllegal(() -> timetable.delete(entryId, "S002"), "student cannot delete another student's class");
        TimetableManager reloadedTimetable = new TimetableManager(4, files, root.resolve("timetable.txt"));
        reloadedTimetable.load(); check(reloadedTimetable.forStudent("S001").length == 1, "timetable reload after restart");
        reloadedTimetable.delete(entryId, "S001"); check(reloadedTimetable.forStudent("S001").length == 0, "timetable delete");

        AnnouncementManager notices = new AnnouncementManager(4, files, root.resolve("announcements.txt"));
        notices.add("Sample notice", "Example content", "Academic", "CS1000");
        check(notices.search("Sample", "Academic", "CS1000").length == 1, "announcement title/category/course search");
        String noticeId = notices.allNewestFirst()[0].getId();
        notices.update(noticeId, "Edited notice", "Updated content", "General Notice", "");
        check(notices.search("Edited", "General Notice", "").length == 1, "announcement edit");
        notices.delete(noticeId); check(notices.allNewestFirst().length == 0, "announcement delete");

        CampusServiceManager services = new CampusServiceManager(3, files, root.resolve("services.txt"));
        CampusService sample = new CampusService("SV1", "Sample service", "Facilities", "Verified sample description", "Block team supplied", "1", "", "", "", "");
        services.add(sample); check(services.search("sample", "Facilities").length == 1, "service search/category filter");
        services.update(new CampusService("SV1", "Edited service", "Facilities", "Edited description", "", "", "", "", "", ""));
        check(services.search("Edited", "").length == 1, "service edit"); services.delete("SV1");
        check(services.all().length == 0, "service delete");

        FeedbackManager feedback = new FeedbackManager(4, files, root.resolve("feedback.txt"));
        feedback.submit("S001", "Suggestion", "Example subject", "Example message");
        check(feedback.forStudent("S001").length == 1, "student feedback lookup");
        check(feedback.forStudent("S002").length == 0, "feedback private to submitting student");
        check(feedback.allForAdmin().length == 1, "administrator feedback review data");
        FeedbackManager reloadedFeedback = new FeedbackManager(4, files, root.resolve("feedback.txt"));
        reloadedFeedback.load(); check(reloadedFeedback.allForAdmin().length == 1, "feedback reload after restart");
        String feedbackId = reloadedFeedback.allForAdmin()[0].getId();
        reloadedFeedback.delete(feedbackId); check(reloadedFeedback.allForAdmin().length == 0, "administrator feedback delete");

        AIHelper noProvider = new AIHelper(root.resolve("missing-config.txt"), root.resolve("ai_log.txt"), 1000);
        check(noProvider.ask("This is a check").contains("not configured"), "AI setup message without provider configuration");
        check(Files.readString(root.resolve("ai_log.txt")).contains("not configured"), "AI setup response logged");

        System.out.println("PASS: " + checks + " acceptance checks");
        System.out.println("Temporary test data: " + root);
    }

    private static void checkCodec() {
        String[] fields = {"a|b", "back\\slash", "line one\nline two", ""};
        String[] decoded = RecordCodec.decode(RecordCodec.encode(fields), fields.length);
        for (int i=0;i<fields.length;i++) check(fields[i].equals(decoded[i]), "TXT delimiter escaping round trip at field " + i + ": expected [" + fields[i] + "] but got [" + decoded[i] + "]");
    }
    private static void check(boolean condition, String description) {
        checks++;
        if (!condition) throw new AssertionError("FAIL: " + description);
    }
    private static void expectIllegal(CheckedAction action, String description) throws Exception {
        checks++;
        try { action.run(); } catch (IllegalArgumentException ex) { return; }
        throw new AssertionError("FAIL: " + description);
    }
    private static void expectIllegalState(CheckedAction action, String description) throws Exception {
        checks++;
        try { action.run(); } catch (IllegalStateException ex) { return; }
        throw new AssertionError("FAIL: " + description);
    }
    @FunctionalInterface private interface CheckedAction { void run() throws Exception; }
}
