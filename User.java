package fskmgenie;

/** Shared, non-secret account information. Passwords are stored as salted hashes. */
public abstract class User {
    private final String studentId;
    private String fullName;
    private String email;
    private String passwordHash;
    private String salt;

    protected User(String studentId, String fullName, String email, String passwordHash, String salt) {
        this.studentId = requireText(studentId, "studentId");
        this.fullName = requireText(fullName, "fullName");
        this.email = requireText(email, "email");
        this.passwordHash = requireText(passwordHash, "passwordHash");
        this.salt = requireText(salt, "salt");
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        return value.trim();
    }

    public abstract String getRole();
    public String getStudentId() { return studentId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = requireText(fullName, "fullName"); }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = requireText(email, "email"); }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = requireText(passwordHash, "passwordHash"); }
    public String getSalt() { return salt; }
    public void setSalt(String salt) { this.salt = requireText(salt, "salt"); }
}
