package fskmgenie;

import java.time.LocalTime;

public final class TimetableEntry {
    private final String id, studentId;
    private String courseName, courseCode, day, startTime, endTime, venue, lecturer;
    public TimetableEntry(String id, String studentId, String courseName, String courseCode, String day,
            String startTime, String endTime, String venue, String lecturer) {
        this.id = required(id, "id"); this.studentId = required(studentId, "studentId");
        setCourseName(courseName); setCourseCode(courseCode); setDay(day);
        setTimes(startTime, endTime); setVenue(venue); this.lecturer = lecturer == null ? "" : lecturer.trim();
    }
    private static String required(String value, String field) { if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required"); return value.trim(); }
    public void setTimes(String start, String end) {
        LocalTime s = LocalTime.parse(required(start, "startTime")); LocalTime e = LocalTime.parse(required(end, "endTime"));
        if (!e.isAfter(s)) throw new IllegalArgumentException("End time must be later than start time");
        startTime = s.toString(); endTime = e.toString();
    }
    public boolean overlaps(TimetableEntry other) {
        if (!day.equalsIgnoreCase(other.day) || !studentId.equals(other.studentId) || id.equals(other.id)) return false;
        LocalTime a = LocalTime.parse(startTime), b = LocalTime.parse(endTime);
        LocalTime c = LocalTime.parse(other.startTime), d = LocalTime.parse(other.endTime);
        return a.isBefore(d) && c.isBefore(b);
    }
    public String getId() { return id; } public String getStudentId() { return studentId; }
    public String getCourseName() { return courseName; } public void setCourseName(String v) { courseName = required(v, "courseName"); }
    public String getCourseCode() { return courseCode; } public void setCourseCode(String v) { courseCode = required(v, "courseCode"); }
    public String getDay() { return day; } public void setDay(String v) { String d = required(v, "day").toUpperCase(); if (!d.matches("MONDAY|TUESDAY|WEDNESDAY|THURSDAY|FRIDAY|SATURDAY|SUNDAY")) throw new IllegalArgumentException("Choose a day from Monday to Sunday"); day = d; }
    public String getStartTime() { return startTime; } public String getEndTime() { return endTime; }
    public String getVenue() { return venue; } public void setVenue(String v) { venue = required(v, "venue"); }
    public String getLecturer() { return lecturer; } public void setLecturer(String v) { lecturer = v == null ? "" : v.trim(); }
}
