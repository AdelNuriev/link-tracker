package backend.academy.linktracker.scrapper.exceptions;

import java.io.Serial;

public class DriverNotFoundException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public DriverNotFoundException(Throwable cause) {
        super("PostgreSQL JDBC Driver not found", cause);
    }
}
