
package com.gsss.visitor;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    public static Connection getConnection() throws SQLException {

        String url = System.getenv("DB_URL");
        String user = System.getenv("DB_USER");
        String password = System.getenv("DB_PASSWORD");

        // Local development defaults
        if (url == null || url.isEmpty()) {
            url = "jdbc:mysql://localhost:3306/principal_visitor_db";
        }

        if (user == null || user.isEmpty()) {
            user = "root";
        }

        if (password == null || password.isEmpty()) {
            throw new SQLException(
                "DB_PASSWORD environment variable is not set."
            );
        }

        return DriverManager.getConnection(url, user, password);
    }
}
