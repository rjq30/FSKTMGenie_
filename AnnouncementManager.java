package fskmgenie;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;

/** Stores announcements in a fixed array and saves them to a TXT file. */
public final class AnnouncementManager {
    private final Announcement[] items;
    private int count;
    private final FileManager files;
    private final Path file;

    public AnnouncementManager(int capacity, FileManager files, Path file) {
        items = new Announcement[capacity];
        this.files = files;
        this.file = file;
    }

    public void load() throws IOException {
        String[] lines = new String[items.length];
        int lineCount = files.readLines(file, lines);
        count = 0;
        for (int i = 0; i < lineCount; i++) {
            try {
                String[] fields = RecordCodec.decode(lines[i], 6);
                items[count] = new Announcement(fields[0], fields[1], fields[2], fields[3], fields[4], fields[5]);
                count++;
            } catch (RuntimeException ex) {
                System.err.println("Skipped malformed announcement record " + (i + 1));
            }
        }
    }

    public Announcement[] allNewestFirst() {
        Announcement[] result = new Announcement[count];
        for (int i = 0; i < count; i++) result[i] = items[i];
        sortNewestFirst(result);
        return result;
    }

    public Announcement[] search(String title, String category, String course) {
        Announcement[] matches = new Announcement[count];
        int matchCount = 0;
        for (int i = 0; i < count; i++) {
            Announcement item = items[i];
            if (title != null && !item.getTitle().toLowerCase().contains(title.toLowerCase())) continue;
            if (category != null && !category.isBlank() && !item.getCategory().equalsIgnoreCase(category)) continue;
            if (course != null && !course.isBlank() && !item.getCourseCode().equalsIgnoreCase(course)) continue;
            matches[matchCount] = item;
            matchCount++;
        }
        Announcement[] result = java.util.Arrays.copyOf(matches, matchCount);
        sortNewestFirst(result);
        return result;
    }

    public void add(String title, String body, String category, String course) throws IOException {
        if (count == items.length) throw new IllegalStateException("Announcement capacity is full");
        String id = "A" + System.currentTimeMillis() + count;
        items[count] = new Announcement(id, title, body, LocalDate.now().toString(), category, course);
        count++;
        try {
            save();
        } catch (IOException ex) {
            count--;
            items[count] = null;
            throw ex;
        }
    }

    public void update(String id, String title, String body, String category, String course) throws IOException {
        int index = indexOf(id);
        if (index < 0) throw new RecordNotFoundException("Announcement not found");
        Announcement previous = items[index];
        Announcement updated = new Announcement(id, title, body, previous.getPublicationDate(), category, course);
        items[index] = updated;
        try {
            save();
        } catch (IOException ex) {
            items[index] = previous;
            throw ex;
        }
    }

    public void delete(String id) throws IOException {
        int index = indexOf(id);
        if (index < 0) throw new RecordNotFoundException("Announcement not found");
        Announcement removed = items[index];
        removeAt(index);
        try {
            save();
        } catch (IOException ex) {
            insertAt(index, removed);
            throw ex;
        }
    }

    private int indexOf(String id) {
        for (int i = 0; i < count; i++) if (items[i].getId().equals(id)) return i;
        return -1;
    }

    private void removeAt(int index) {
        for (int i = index; i < count - 1; i++) items[i] = items[i + 1];
        count--;
        items[count] = null;
    }

    private void insertAt(int index, Announcement item) {
        for (int i = count; i > index; i--) items[i] = items[i - 1];
        items[index] = item;
        count++;
    }

    private void sortNewestFirst(Announcement[] list) {
        for (int i = 0; i < list.length; i++) {
            for (int j = i + 1; j < list.length; j++) {
                if (list[i].getPublicationDate().compareTo(list[j].getPublicationDate()) < 0) {
                    Announcement temporary = list[i];
                    list[i] = list[j];
                    list[j] = temporary;
                }
            }
        }
    }

    private void save() throws IOException {
        String[] lines = new String[count];
        for (int i = 0; i < count; i++) {
            Announcement item = items[i];
            lines[i] = RecordCodec.encode(new String[]{item.getId(), item.getTitle(), item.getContent(),
                    item.getPublicationDate(), item.getCategory(), item.getCourseCode()});
        }
        files.writeLines(file, lines, count);
    }
}
