package fskmgenie;

import java.util.UUID;

/** Fixed-array session table supports concurrent website users; no collection storage. */
public final class SessionManager {
    private final String[] tokens = new String[1000];
    private final User[] users = new User[1000];
    private int tokenCount;
    private int sessionUserCount;
    private User consoleUser;

    public synchronized String createSession(User user) {
        if (user == null) throw new IllegalArgumentException("user is required");
        if (tokenCount == tokens.length || sessionUserCount == users.length) throw new IllegalStateException("Session capacity is full");
        String token = UUID.randomUUID().toString();
        tokens[tokenCount] = token; tokenCount++;
        users[sessionUserCount] = user; sessionUserCount++;
        return token;
    }
    public synchronized User getUser(String token) {
        if (token == null) return null;
        int searchableCount=Math.min(tokenCount,sessionUserCount);
        for (int i=0;i<searchableCount;i++) if (tokens[i].equals(token)) return users[i];
        return null;
    }
    public synchronized void endSession(String token) {
        for (int i=0;i<tokenCount;i++) if (tokens[i].equals(token)) {
            for(int j=i;j<tokenCount-1;j++)tokens[j]=tokens[j+1];
            tokens[--tokenCount]=null;
            for(int j=i;j<sessionUserCount-1;j++)users[j]=users[j+1];
            users[--sessionUserCount]=null;return;
        }
    }
    public void login(User user) { consoleUser = user; }
    public void logout() { consoleUser = null; }
    public User getCurrentUser() { return consoleUser; }
    public boolean isLoggedIn() { return consoleUser != null; }
    public boolean isAdmin() { return consoleUser instanceof Admin; }
}
