package fskmgenie;

/** Thrown when a class overlaps another class of the same student on the same day. */
public final class TimetableConflictException extends FSKTMGenieException {
    public TimetableConflictException(String message) { super("TIMETABLE_CONFLICT", message); }
}
