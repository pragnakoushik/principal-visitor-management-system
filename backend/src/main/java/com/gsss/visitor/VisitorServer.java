
package com.gsss.visitor;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import java.time.LocalDateTime;
import java.time.ZoneId;

public class VisitorServer {

    // Hosting service can provide its own port.
    // If no port is provided, local development uses 8080.
    private static final int PORT = Integer.parseInt(
            System.getenv().getOrDefault("PORT", "8080")
    );

    private static final Path WEBSITE_FOLDER =
            Paths.get("..").toAbsolutePath().normalize();

    // Validation patterns
    private static final String NAME_PATTERN =
            "^[\\p{L}\\p{M}][\\p{L}\\p{M} .'-]*$";

    private static final String DESIGNATION_PATTERN =
            "^(?=.*[\\p{L}])[\\p{L}\\p{M} .,'()&/-]+$";

    private static final String ORGANIZATION_PATTERN =
            "^(?=.*[\\p{L}\\p{N}])[\\p{L}\\p{M}\\p{N} .,'()&/-]+$";

    private static final String PLACE_PATTERN =
            "^(?=.*[\\p{L}\\p{N}])[\\p{L}\\p{M}\\p{N} .,'()&/-]+$";

    private static final String PURPOSE_PATTERN =
            "^(?=.*[\\p{L}\\p{N}])[\\p{L}\\p{M}\\p{N} .,'()&/-]+$";

    // All valid dropdown choices
    private static final String[] ALLOWED_PURPOSE_TYPES = {
            "Official Discussion",
            "Admission Enquiry",
            "Academic Discussion",
            "Personal Meeting",
            "Business Meeting",
            "Confidential",
            "Other"
    };

    public static void main(String[] args) throws IOException {

        // Listen on all network interfaces for online hosting.
        HttpServer server = HttpServer.create(
                new InetSocketAddress("0.0.0.0", PORT), 0);

        server.createContext("/api/visitors",
                VisitorServer::handleRegistration);

        server.createContext("/", VisitorServer::serveWebsite);

        server.setExecutor(null);
        server.start();

        System.out.println("Visitor Management Server Started!");
        System.out.println("Server running on port: " + PORT);
    }

    private static void handleRegistration(HttpExchange exchange)
            throws IOException {

        if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
            sendJson(exchange, 405,
                    "{\"success\":false,\"message\":\"Method not allowed.\"}");
            return;
        }

        try {
            String requestBody = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8);

            JsonObject data = JsonParser.parseString(requestBody)
                    .getAsJsonObject();

            String name = getValue(data, "visitorName");
            String contact = getValue(data, "contact");
            String designation = getValue(data, "designation");
            String organization = getValue(data, "organization");

            String purposeType = getValue(data, "purposeType");
            String purpose = getValue(data, "purpose");

            String place = getValue(data, "place");
            String reference = getValue(data, "reference");

            // Required field validation
            if (name.isEmpty()
                    || contact.isEmpty()
                    || designation.isEmpty()
                    || organization.isEmpty()
                    || purposeType.isEmpty()
                    || purpose.isEmpty()
                    || place.isEmpty()) {

                sendJson(exchange, 400,
                        "{\"success\":false,\"message\":\"Please fill all required fields.\"}");
                return;
            }

            // Visitor name validation
            if (name.length() < 2
                    || name.length() > 100
                    || !name.matches(NAME_PATTERN)) {

                sendJson(exchange, 400,
                        "{\"success\":false,\"message\":\"Enter a valid visitor name.\"}");
                return;
            }

            // Indian mobile number validation
            if (!contact.matches("[6-9][0-9]{9}")) {

                sendJson(exchange, 400,
                        "{\"success\":false,\"message\":\"Enter a valid 10-digit mobile number.\"}");
                return;
            }

            // Designation validation
            if (designation.length() < 2
                    || designation.length() > 100
                    || !designation.matches(DESIGNATION_PATTERN)) {

                sendJson(exchange, 400,
                        "{\"success\":false,\"message\":\"Enter a valid designation.\"}");
                return;
            }

            // Organization validation
            if (organization.length() < 2
                    || organization.length() > 150
                    || !organization.matches(ORGANIZATION_PATTERN)) {

                sendJson(exchange, 400,
                        "{\"success\":false,\"message\":\"Enter a valid organization name.\"}");
                return;
            }

            // Validate the selected purpose type
            boolean validPurposeType = false;

            for (String allowed : ALLOWED_PURPOSE_TYPES) {
                if (purposeType.equals(allowed)) {
                    validPurposeType = true;
                    break;
                }
            }

            if (!validPurposeType) {
                sendJson(exchange, 400,
                        "{\"success\":false,\"message\":\"Select a valid purpose of visit.\"}");
                return;
            }

            // Validate purpose according to the selected option
            if (purposeType.equals("Other")) {

                if (purpose.length() < 2
                        || purpose.length() > 200
                        || !purpose.matches(PURPOSE_PATTERN)) {

                    sendJson(exchange, 400,
                            "{\"success\":false,\"message\":\"Enter a valid description for the purpose of visit.\"}");
                    return;
                }

            } else {

                if (!purpose.equals(purposeType)) {

                    sendJson(exchange, 400,
                            "{\"success\":false,\"message\":\"Purpose does not match the selected option.\"}");
                    return;
                }
            }

            // Place validation
            if (place.length() < 2
                    || place.length() > 100
                    || !place.matches(PLACE_PATTERN)) {

                sendJson(exchange, 400,
                        "{\"success\":false,\"message\":\"Enter a valid place.\"}");
                return;
            }

            // Optional reference person validation
            if (!reference.isEmpty()
                    && (reference.length() < 2
                    || reference.length() > 100
                    || !reference.matches(NAME_PATTERN))) {

                sendJson(exchange, 400,
                        "{\"success\":false,\"message\":\"Enter a valid reference name.\"}");
                return;
            }

            // Generate official visit date and time on the server
            LocalDateTime now = LocalDateTime.now(
                    ZoneId.of("Asia/Kolkata"));

            String sql = """
                    INSERT INTO visitors
                    (visitor_name, contact, designation,
                     organization, purpose, place, reference_person,
                     visit_date, visit_time)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """;

            try (Connection connection =
                         DatabaseConnection.getConnection();

                 PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, name);
                statement.setString(2, contact);
                statement.setString(3, designation);
                statement.setString(4, organization);
                statement.setString(5, purpose);
                statement.setString(6, place);

                statement.setString(7,
                        reference.isEmpty() ? null : reference);

                statement.setDate(8,
                        java.sql.Date.valueOf(now.toLocalDate()));

                statement.setTime(9,
                        java.sql.Time.valueOf(now.toLocalTime()));

                statement.executeUpdate();
            }

            sendJson(exchange, 201,
                    "{\"success\":true,\"message\":\"Registration successful!\"}");

        } catch (SQLException e) {

            System.out.println("Database error: " + e.getMessage());

            sendJson(exchange, 500,
                    "{\"success\":false,\"message\":\"Unable to save registration. Please try again.\"}");

        } catch (Exception e) {

            System.out.println("Request error: " + e.getMessage());

            sendJson(exchange, 400,
                    "{\"success\":false,\"message\":\"Invalid registration data.\"}");
        }
    }

    // Read only string values from the JSON request
    private static String getValue(JsonObject data, String key) {

        if (!data.has(key) || data.get(key).isJsonNull()) {
            return "";
        }

        if (!data.get(key).isJsonPrimitive()) {
            throw new IllegalArgumentException(
                    "Invalid value for " + key);
        }

        JsonPrimitive value = data.getAsJsonPrimitive(key);

        if (!value.isString()) {
            throw new IllegalArgumentException(
                    "Expected text for " + key);
        }

        return value.getAsString().strip();
    }

    // Send JSON response to the browser
    private static void sendJson(
            HttpExchange exchange, int status, String response)
            throws IOException {

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type", "application/json; charset=UTF-8");

        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    // Serve the website files
    private static void serveWebsite(HttpExchange exchange)
            throws IOException {

        if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }

        String requestedPath = exchange.getRequestURI().getPath();

        if (requestedPath.equals("/")) {
            requestedPath = "/index.html";
        }

        Path file = WEBSITE_FOLDER.resolve(
                requestedPath.substring(1)).normalize();

        if (!file.startsWith(WEBSITE_FOLDER)
                || !Files.isRegularFile(file)) {

            exchange.sendResponseHeaders(404, -1);
            exchange.close();
            return;
        }

        String contentType = "application/octet-stream";
        String fileName = file.getFileName().toString();

        if (fileName.endsWith(".html")) {
            contentType = "text/html; charset=UTF-8";
        } else if (fileName.endsWith(".css")) {
            contentType = "text/css; charset=UTF-8";
        } else if (fileName.endsWith(".js")) {
            contentType = "application/javascript; charset=UTF-8";
        } else if (fileName.endsWith(".png")) {
            contentType = "image/png";
        }

        exchange.getResponseHeaders().set(
                "Content-Type", contentType);

        byte[] content = Files.readAllBytes(file);

        exchange.sendResponseHeaders(200, content.length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(content);
        }
    }
}
