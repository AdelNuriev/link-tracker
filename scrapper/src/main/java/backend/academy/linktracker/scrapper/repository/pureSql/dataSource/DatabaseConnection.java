package backend.academy.linktracker.scrapper.repository.pureSql.dataSource;

import java.sql.Connection;
import java.sql.SQLException;

public interface DatabaseConnection {
    Connection getConnection() throws SQLException;
}
