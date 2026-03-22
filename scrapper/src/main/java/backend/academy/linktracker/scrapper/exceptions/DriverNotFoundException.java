package backend.academy.linktracker.scrapper.exceptions;

public class DriverNotFoundException extends RuntimeException {
    public DriverNotFoundException(Throwable cause) {
        super("PostgreSQL JDBC Driver not found", cause);
    }
}
