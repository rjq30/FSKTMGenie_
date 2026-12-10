package fskmgenie;

/** Thrown when a student ID or email is already registered. */
public final class DuplicateAccountException extends FSKTMGenieException {
    public DuplicateAccountException(String message) { super("DUPLICATE_ACCOUNT", message); }
}
