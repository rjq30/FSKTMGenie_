package fskmgenie;

import java.io.IOException;
import java.nio.file.Path;

public final class TimetableManager {
    private TimetableEntry[] entries; private int entryCount;
    private final FileManager files; private final Path file;
    public TimetableManager(int capacity, FileManager files, Path file) { entries = new TimetableEntry[capacity]; this.files = files; this.file = file; }
    public void load() throws IOException {
        String[] lines = files.readLines(file); ensureCapacity(lines.length); entryCount = 0;
        for (int i = 0; i < lines.length; i++) try {
            String[] f = RecordCodec.decode(lines[i], 9);
            entries[entryCount++] = new TimetableEntry(f[0],f[1],f[2],f[3],f[4],f[5],f[6],f[7],f[8]);
        } catch (RuntimeException ex) { System.err.println("Skipped malformed timetable record " + (i + 1)); }
    }
    public String add(String studentId, String name, String code, String day, String start, String end, String venue, String lecturer) throws IOException {
        ensureCapacity(entryCount + 1); String id = "T" + System.currentTimeMillis() + entryCount;
        TimetableEntry item = new TimetableEntry(id,studentId,name,code,day,start,end,venue,lecturer);
        if (hasConflict(item)) throw new TimetableConflictException("This class overlaps another class on that day");
        entries[entryCount++] = item; try { save(); } catch (IOException ex) { entries[--entryCount] = null; throw ex; } return id;
    }
    public void update(String id, String studentId, String name, String code, String day, String start, String end, String venue, String lecturer) throws IOException {
        int at = indexOf(id); if (at < 0 || !entries[at].getStudentId().equals(studentId)) throw new RecordNotFoundException("Timetable entry not found");
        TimetableEntry replacement = new TimetableEntry(id,studentId,name,code,day,start,end,venue,lecturer);
        for (int i=0;i<entryCount;i++) if (i != at && studentId.equals(entries[i].getStudentId()) && replacement.overlaps(entries[i])) throw new TimetableConflictException("This class overlaps another class on that day");
        TimetableEntry old = entries[at]; entries[at] = replacement; try { save(); } catch (IOException ex) { entries[at] = old; throw ex; }
    }
    public void delete(String id, String studentId) throws IOException {
        int at = indexOf(id); if (at < 0 || !entries[at].getStudentId().equals(studentId)) throw new RecordNotFoundException("Timetable entry not found");
        TimetableEntry old = entries[at]; removeAt(at); try { save(); } catch (IOException ex) { insertAt(at, old); throw ex; }
    }
    private boolean hasConflict(TimetableEntry item) { for(int i=0;i<entryCount;i++) if(item.getStudentId().equals(entries[i].getStudentId()) && item.overlaps(entries[i])) return true; return false; }
    public TimetableEntry[] forStudent(String studentId) { TimetableEntry[] result = new TimetableEntry[entryCount]; int count=0; for(int i=0;i<entryCount;i++) if(entries[i].getStudentId().equals(studentId)) result[count++]=entries[i]; return java.util.Arrays.copyOf(result,count); }
    public int getEntryCount() { return entryCount; }
    private int indexOf(String id) { for(int i=0;i<entryCount;i++) if(entries[i].getId().equals(id)) return i; return -1; }
    private void ensureCapacity(int required) {
        if (required <= entries.length) return;
        int capacity = Math.max(1, entries.length);
        while (capacity < required) {
            if (capacity > Integer.MAX_VALUE / 2) { capacity = required; break; }
            capacity *= 2;
        }
        entries = java.util.Arrays.copyOf(entries, capacity);
    }
    private void removeAt(int at) { for(int i=at;i<entryCount-1;i++) entries[i]=entries[i+1]; entries[--entryCount]=null; }
    private void insertAt(int at, TimetableEntry entry) { for(int i=entryCount;i>at;i--) entries[i]=entries[i-1]; entries[at]=entry; entryCount++; }
    private void save() throws IOException { String[] lines=new String[entryCount]; for(int i=0;i<entryCount;i++){ TimetableEntry e=entries[i]; lines[i]=RecordCodec.encode(new String[]{e.getId(),e.getStudentId(),e.getCourseName(),e.getCourseCode(),e.getDay(),e.getStartTime(),e.getEndTime(),e.getVenue(),e.getLecturer()}); } files.writeLines(file,lines,entryCount); }
}
