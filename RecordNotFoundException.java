package fskmgenie;

/** Thrown when a timetable entry, service, announcement or feedback record cannot be found. */
public final class RecordNotFoundException extends FSKTMGenieException {
    public RecordNotFoundException(String message) { super("RECORD_NOT_FOUND", message); }
}
