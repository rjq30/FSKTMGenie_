package fskmgenie;

/** Administrator accounts are provisioned by the project team, never by public registration. */
public final class Admin extends User {
    public Admin(String studentId, String fullName, String email, String passwordHash, String salt) {
        super(studentId, fullName, email, passwordHash, salt);
    }
    @Override public String getRole() { return "ADMIN"; }
}
