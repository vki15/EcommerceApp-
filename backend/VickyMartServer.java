import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class VickyMartServer {

    private static final int PORT = 8080;

    private static final String USERS_FILE = "users.json";

    public static void main(String[] args) throws Exception {

        createUsersFile();

        HttpServer server = HttpServer.create(
                new InetSocketAddress(PORT),
                0
        );

        // Register API
        server.createContext("/register", VickyMartServer::handleRegister);

        // Login API
        server.createContext("/login", VickyMartServer::handleLogin);

        // Start server
        server.setExecutor(null);
        server.start();

        System.out.println("----------------------------------------");
        System.out.println("        VICKY MART SERVER");
        System.out.println("----------------------------------------");
        System.out.println(
                "Server started at: http://localhost:" + PORT
        );
        System.out.println("Register API: http://localhost:" + PORT + "/register");
        System.out.println("Login API: http://localhost:" + PORT + "/login");
        System.out.println("----------------------------------------");
    }


    // =========================================================
    // CREATE users.json IF IT DOES NOT EXIST
    // =========================================================

    private static void createUsersFile() {

        try {

            File file = new File(USERS_FILE);

            if (!file.exists()) {

                FileWriter writer = new FileWriter(file);

                writer.write("[]");

                writer.close();

                System.out.println("users.json created.");

            }

        } catch (IOException e) {

            System.out.println(
                    "Error creating users.json: " +
                    e.getMessage()
            );

        }
    }


    // =========================================================
    // REGISTER
    // =========================================================

    private static void handleRegister(HttpExchange exchange)
            throws IOException {

        // Allow browser requests
        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {

            sendResponse(
                    exchange,
                    200,
                    ""
            );

            return;
        }

        // Only POST is allowed
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {

            sendResponse(
                    exchange,
                    405,
                    "{\"success\":false,\"message\":\"Method not allowed\"}"
            );

            return;
        }

        // Read request body
        String requestBody = readRequestBody(exchange);

        System.out.println("Register request:");
        System.out.println(requestBody);

        // Extract values
        String name = getJsonValue(requestBody, "name");
        String email = getJsonValue(requestBody, "email");
        String password = getJsonValue(requestBody, "password");

        // Validate fields
        if (name.isEmpty() ||
                email.isEmpty() ||
                password.isEmpty()) {

            sendResponse(
                    exchange,
                    400,
                    "{\"success\":false,\"message\":\"All fields are required.\"}"
            );

            return;
        }

        // Read users
        List<User> users = readUsers();

        // Check duplicate email
        for (User user : users) {

            if (user.email.equalsIgnoreCase(email)) {

                sendResponse(
                        exchange,
                        409,
                        "{\"success\":false,\"message\":\"Email already registered.\"}"
                );

                return;
            }
        }

        // Create new user
        User newUser = new User(
                name,
                email,
                password
        );

        users.add(newUser);

        // Save users
        saveUsers(users);

        System.out.println(
                "New user registered: " + email
        );

        sendResponse(
                exchange,
                200,
                "{\"success\":true,\"message\":\"Registration successful.\"}"
        );
    }


    // =========================================================
    // LOGIN
    // =========================================================

    private static void handleLogin(HttpExchange exchange)
            throws IOException {

        // Allow browser requests
        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {

            sendResponse(
                    exchange,
                    200,
                    ""
            );

            return;
        }

        // Only POST is allowed
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {

            sendResponse(
                    exchange,
                    405,
                    "{\"success\":false,\"message\":\"Method not allowed\"}"
            );

            return;
        }

        // Read request body
        String requestBody = readRequestBody(exchange);

        System.out.println("Login request:");
        System.out.println(requestBody);

        // Extract email and password
        String email = getJsonValue(
                requestBody,
                "email"
        );

        String password = getJsonValue(
                requestBody,
                "password"
        );

        // Validate fields
        if (email.isEmpty() ||
                password.isEmpty()) {

            sendResponse(
                    exchange,
                    400,
                    "{\"success\":false,\"message\":\"Email and password are required.\"}"
            );

            return;
        }

        // Read users
        List<User> users = readUsers();

        // Check login
        for (User user : users) {

            if (user.email.equalsIgnoreCase(email) &&
                    user.password.equals(password)) {

                System.out.println(
                        "Successful login: " + email
                );

                String response =
                        "{"
                        + "\"success\":true,"
                        + "\"message\":\"Login successful\","
                        + "\"user\":{"
                        + "\"name\":\"" + escapeJson(user.name) + "\","
                        + "\"email\":\"" + escapeJson(user.email) + "\""
                        + "}"
                        + "}";

                sendResponse(
                        exchange,
                        200,
                        response
                );

                return;
            }
        }

        // Login failed
        System.out.println(
                "Failed login attempt: " + email
        );

        sendResponse(
                exchange,
                401,
                "{\"success\":false,\"message\":\"Invalid email or password.\"}"
        );
    }


    // =========================================================
    // READ REQUEST BODY
    // =========================================================

    private static String readRequestBody(
            HttpExchange exchange
    ) throws IOException {

        InputStream inputStream =
                exchange.getRequestBody();

        BufferedReader reader =
                new BufferedReader(
                        new InputStreamReader(
                                inputStream,
                                StandardCharsets.UTF_8
                        )
                );

        StringBuilder body =
                new StringBuilder();

        String line;

        while ((line = reader.readLine()) != null) {

            body.append(line);
        }

        return body.toString();
    }


    // =========================================================
    // GET VALUE FROM SIMPLE JSON
    // =========================================================

    private static String getJsonValue(
            String json,
            String key
    ) {

        String searchKey =
                "\"" + key + "\"";

        int keyPosition =
                json.indexOf(searchKey);

        if (keyPosition == -1) {
            return "";
        }

        int colonPosition =
                json.indexOf(
                        ":",
                        keyPosition
                );

        if (colonPosition == -1) {
            return "";
        }

        int firstQuote =
                json.indexOf(
                        "\"",
                        colonPosition
                );

        if (firstQuote == -1) {
            return "";
        }

        int secondQuote =
                json.indexOf(
                        "\"",
                        firstQuote + 1
                );

        if (secondQuote == -1) {
            return "";
        }

        return json.substring(
                firstQuote + 1,
                secondQuote
        );
    }


    // =========================================================
    // READ USERS FROM users.json
    // =========================================================

    private static List<User> readUsers() {

        List<User> users =
                new ArrayList<>();

        try {

            Path path =
                    Paths.get(USERS_FILE);

            if (!Files.exists(path)) {
                return users;
            }

            String json =
                    Files.readString(
                            path,
                            StandardCharsets.UTF_8
                    ).trim();

            // Empty JSON array
            if (json.equals("[]") ||
                    json.isEmpty()) {

                return users;
            }

            // Remove [ and ]
            json =
                    json.substring(
                            1,
                            json.length() - 1
                    );

            // Split user objects
            String[] objects =
                    json.split("\\},\\s*\\{");

            for (String object : objects) {

                object =
                        object
                                .replace("{", "")
                                .replace("}", "");

                String name =
                        getJsonValue(
                                "{" + object + "}",
                                "name"
                        );

                String email =
                        getJsonValue(
                                "{" + object + "}",
                                "email"
                        );

                String password =
                        getJsonValue(
                                "{" + object + "}",
                                "password"
                        );

                if (!email.isEmpty()) {

                    users.add(
                            new User(
                                    name,
                                    email,
                                    password
                            )
                    );
                }
            }

        } catch (Exception e) {

            System.out.println(
                    "Error reading users.json: " +
                    e.getMessage()
            );
        }

        return users;
    }


    // =========================================================
    // SAVE USERS TO users.json
    // =========================================================

    private static void saveUsers(
            List<User> users
    ) {

        try {

            StringBuilder json =
                    new StringBuilder();

            json.append("[\n");

            for (int i = 0;
                 i < users.size();
                 i++) {

                User user = users.get(i);

                json.append("    {");
                json.append("\"name\":\"")
                        .append(escapeJson(user.name))
                        .append("\",");
                json.append("\"email\":\"")
                        .append(escapeJson(user.email))
                        .append("\",");
                json.append("\"password\":\"")
                        .append(escapeJson(user.password))
                        .append("\"");
                json.append("}");

                if (i < users.size() - 1) {
                    json.append(",");
                }

                json.append("\n");
            }

            json.append("]");

            Files.writeString(
                    Paths.get(USERS_FILE),
                    json.toString(),
                    StandardCharsets.UTF_8
            );

        } catch (IOException e) {

            System.out.println(
                    "Error saving users.json: " +
                    e.getMessage()
            );
        }
    }


    // =========================================================
    // SEND RESPONSE TO BROWSER
    // =========================================================

    private static void sendResponse(
            HttpExchange exchange,
            int statusCode,
            String response
    ) throws IOException {

        byte[] responseBytes =
                response.getBytes(
                        StandardCharsets.UTF_8
                );

        exchange.getResponseHeaders()
                .set(
                        "Content-Type",
                        "application/json"
                );

        exchange.sendResponseHeaders(
                statusCode,
                responseBytes.length
        );

        OutputStream outputStream =
                exchange.getResponseBody();

        outputStream.write(
                responseBytes
        );

        outputStream.close();
    }


    // =========================================================
    // CORS HEADERS
    // =========================================================

    private static void addCorsHeaders(
            HttpExchange exchange
    ) {

        exchange.getResponseHeaders()
                .add(
                        "Access-Control-Allow-Origin",
                        "*"
                );

        exchange.getResponseHeaders()
                .add(
                        "Access-Control-Allow-Methods",
                        "GET, POST, OPTIONS"
                );

        exchange.getResponseHeaders()
                .add(
                        "Access-Control-Allow-Headers",
                        "Content-Type"
                );
    }


    // =========================================================
    // ESCAPE JSON SPECIAL CHARACTERS
    // =========================================================

    private static String escapeJson(
            String value
    ) {

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }


    // =========================================================
    // USER CLASS
    // =========================================================

    static class User {

        String name;
        String email;
        String password;

        User(
                String name,
                String email,
                String password
        ) {

            this.name = name;
            this.email = email;
            this.password = password;
        }
    }
}