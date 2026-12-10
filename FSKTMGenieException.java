package fskmgenie;

/** Parent of the project's own exceptions. Extends IllegalArgumentException so existing handlers keep working. */
public abstract class FSKTMGenieException extends IllegalArgumentException {
    private final String errorCode;
    protected FSKTMGenieException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
    public String getErrorCode() { return errorCode; }
}
