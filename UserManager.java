package fskmgenie;

import java.io.IOException;
import java.nio.file.Path;
import java.security.GeneralSecurityException;

/** Owns the account array and its separate live-record counter. */
public final class UserManager {
    private final User[] users;
    private int userCount;
    private final FileManager files;
    private final PasswordHasher hasher;
    private final Path file;

    public UserManager(int capacity, FileManager files, PasswordHasher hasher, Path file) {
        if (capacity < 1) throw new IllegalArgumentException("capacity must be positive");
        this.users = new User[capacity];
        this.files = files;
        this.hasher = hasher;
        this.file = file;
    }

    public void load() throws IOException {
        String[] lines = new String[users.length];
        int lineCount = files.readLines(file, lines);
        userCount = 0;
        for (int i = 0; i < lineCount; i++) {
            try {
                String[] f = RecordCodec.decode(lines[i], 6);
                User user = "ADMIN".equals(f[5])
                        ? new Admin(f[0], f[1], f[2], f[3], f[4])
                        : new Student(f[0], f[1], f[2], f[3], f[4]);
                if (findById(user.getStudentId()) == null && userCount < users.length) users[userCount++] = user;
            } catch (RuntimeException ex) {
                System.err.println("Skipped malformed account record " + (i + 1));
            }
        }
    }

    public Student register(String id, String name, String email, String password)
            throws GeneralSecurityException, IOException {
        if (userCount == users.length) throw new IllegalStateException("Account capacity is full");
        if (findById(id) != null) throw new DuplicateAccountException("Student ID is already registered");
        if (findByEmail(email) != null) throw new DuplicateAccountException("Email is already registered");
        if (id == null || id.isBlank() || name == null || name.isBlank() || email == null || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
            throw new InvalidInputException("Enter a student ID, full name, and valid email");
        if (password == null || password.length() < 8) throw new InvalidInputException("Password must be at least 8 characters");
        String salt = hasher.createSalt();
        Student student = new Student(id.trim(), name.trim(), email.trim().toLowerCase(), hasher.hash(password, salt), salt);
        users[userCount++] = student;
        try { save(); } catch (IOException ex) { users[--userCount] = null; throw ex; }
        return student;
    }

    public User login(String idOrEmail, String password) throws GeneralSecurityException {
        User user = findById(idOrEmail);
        if (user == null) user = findByEmail(idOrEmail);
        if (user == null || !hasher.verify(password, user.getSalt(), user.getPasswordHash())) return null;
        return user;
    }

    public User findById(String id) {
        if (id == null) return null;
        for (int i = 0; i < userCount; i++) if (users[i].getStudentId().equalsIgnoreCase(id.trim())) return users[i];
        return null;
    }

    private User findByEmail(String email) {
        if (email == null) return null;
        for (int i = 0; i < userCount; i++) if (users[i].getEmail().equalsIgnoreCase(email.trim())) return users[i];
        return null;
    }

    public void provisionAdmin(String id, String name, String email, String password)
            throws GeneralSecurityException, IOException {
        if (findById(id) != null || findByEmail(email) != null) throw new DuplicateAccountException("Account already exists");
        if (userCount == users.length) throw new IllegalStateException("Account capacity is full");
        String salt = hasher.createSalt();
        users[userCount++] = new Admin(id, name, email, hasher.hash(password, salt), salt);
        try { save(); } catch (IOException ex) { users[--userCount] = null; throw ex; }
    }

    public void save() throws IOException {
        String[] lines = new String[userCount];
        for (int i = 0; i < userCount; i++) {
            User u = users[i];
            lines[i] = RecordCodec.encode(new String[]{u.getStudentId(), u.getFullName(), u.getEmail(), u.getPasswordHash(), u.getSalt(), u.getRole()});
        }
        files.writeLines(file, lines, userCount);
    }

    public int getUserCount() { return userCount; }
}
