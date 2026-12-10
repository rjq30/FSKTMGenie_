package fskmgenie;

public final class Student extends User {
    public Student(String studentId, String fullName, String email, String passwordHash, String salt) {
        super(studentId, fullName, email, passwordHash, salt);
    }
    @Override public String getRole() { return "STUDENT"; }
}
