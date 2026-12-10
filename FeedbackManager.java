package fskmgenie;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;

/** Owns feedback records and controls student/admin access. */
public final class FeedbackManager {
    private final Feedback[] feedbackItems;
    private int feedbackCount;
    private final FileManager files;
    private final Path file;

    public FeedbackManager(int capacity, FileManager files, Path file) {
        feedbackItems = new Feedback[capacity];
        this.files = files;
        this.file = file;
    }

    public void load() throws IOException {
        String[] lines = new String[feedbackItems.length];
        int lineCount = files.readLines(file, lines);
        feedbackCount = 0;
        for (int i = 0; i < lineCount; i++) {
            try {
                String[] fields = RecordCodec.decode(lines[i], 6);
                feedbackItems[feedbackCount] = new Feedback(fields[0], fields[1], fields[2], fields[3], fields[4], fields[5]);
                feedbackCount++;
            } catch (RuntimeException ex) {
                System.err.println("Skipped malformed feedback record " + (i + 1));
            }
        }
    }

    public void submit(String studentId, String category, String subject, String message) throws IOException {
        if (feedbackCount == feedbackItems.length) throw new IllegalStateException("Feedback capacity is full");
        String id = "F" + System.currentTimeMillis() + feedbackCount;
        feedbackItems[feedbackCount] = new Feedback(id, studentId, category, subject, message, LocalDateTime.now().toString());
        feedbackCount++;
        try {
            save();
        } catch (IOException ex) {
            feedbackCount--;
            feedbackItems[feedbackCount] = null;
            throw ex;
        }
    }

    public Feedback[] forStudent(String studentId) {
        Feedback[] matches = new Feedback[feedbackCount];
        int matchCount = 0;
        for (int i = 0; i < feedbackCount; i++) {
            if (feedbackItems[i].getStudentId().equals(studentId)) {
                matches[matchCount] = feedbackItems[i];
                matchCount++;
            }
        }
        return java.util.Arrays.copyOf(matches, matchCount);
    }

    public Feedback[] allForAdmin() {
        return java.util.Arrays.copyOf(feedbackItems, feedbackCount);
    }

    public void delete(String id) throws IOException {
        int index = indexOf(id);
        if (index < 0) throw new RecordNotFoundException("Feedback record not found");
        Feedback removed = feedbackItems[index];
        removeAt(index);
        try {
            save();
        } catch (IOException ex) {
            insertAt(index, removed);
            throw ex;
        }
    }

    private int indexOf(String id) {
        for (int i = 0; i < feedbackCount; i++) if (feedbackItems[i].getId().equals(id)) return i;
        return -1;
    }

    private void removeAt(int index) {
        for (int i = index; i < feedbackCount - 1; i++) feedbackItems[i] = feedbackItems[i + 1];
        feedbackCount--;
        feedbackItems[feedbackCount] = null;
    }

    private void insertAt(int index, Feedback item) {
        for (int i = feedbackCount; i > index; i--) feedbackItems[i] = feedbackItems[i - 1];
        feedbackItems[index] = item;
        feedbackCount++;
    }

    private void save() throws IOException {
        String[] lines = new String[feedbackCount];
        for (int i = 0; i < feedbackCount; i++) {
            Feedback item = feedbackItems[i];
            lines[i] = RecordCodec.encode(new String[]{item.getId(), item.getStudentId(), item.getCategory(),
                    item.getSubject(), item.getMessage(), item.getSubmissionDate()});
        }
        files.writeLines(file, lines, feedbackCount);
    }
}
