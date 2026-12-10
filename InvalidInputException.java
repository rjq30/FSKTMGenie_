package fskmgenie;

/** Thrown when registration details are missing or invalid (blank fields, bad email, short password). */
public final class InvalidInputException extends FSKTMGenieException {
    public InvalidInputException(String message) { super("INVALID_INPUT", message); }
}
