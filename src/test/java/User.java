import java.util.HashMap;
import java.util.Map;

public final class User {
    private final int userId;
    public String userName;
    public final Map<String, String> profile = new  HashMap<>();

    public User(int userId, String userName) {
        this.userId = userId;
        this.userName = userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public int getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }
}
