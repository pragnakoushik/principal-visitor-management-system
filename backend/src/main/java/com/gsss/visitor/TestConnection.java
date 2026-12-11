
package com.gsss.visitor;

import java.sql.Connection;
import java.sql.SQLException;

public class TestConnection {

    public static void main(String[] args) {

        try {
            Connection connection = DatabaseConnection.getConnection();

            System.out.println("SUCCESS!");
            System.out.println("Java connected to MySQL.");
            System.out.println("Database: principal_visitor_db");

            connection.close();

        } catch (SQLException e) {
            System.out.println("Connection failed!");
            System.out.println(e.getMessage());
        }
    }
}
