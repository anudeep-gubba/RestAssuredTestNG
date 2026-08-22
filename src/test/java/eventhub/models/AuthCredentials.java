package eventhub.models;

// Request body for POST /auth/register and POST /auth/login.
public class AuthCredentials {
    private String email;
    private String password;

    public AuthCredentials() { }

    public AuthCredentials(String email, String password) {
        this.email = email;
        this.password = password;
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
