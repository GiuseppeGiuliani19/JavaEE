package com.example.javaee;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Database settings come from the environment, never from the source code. */
final class Db {
    static {
        try { // dentro Tomcat il driver nel WAR non si registra da solo
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private Db() {
    }

    static Connection connect() throws SQLException {
        return DriverManager.getConnection(
                env("DB_URL", "jdbc:mysql://localhost:3306/db_web"),
                env("DB_USER", "root"),
                env("DB_PASSWORD", ""));
    }

    static String json(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (char c : value.toCharArray()) {
            if (c == '"' || c == '\\') {
                out.append('\\').append(c);
            } else if (c < 0x20) {
                out.append(String.format("\\u%04x", (int) c));
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    /** Istante in formato ISO, uguale per ogni browser e fuso orario, oppure null. */
    static String jsonTime(java.sql.Timestamp time) {
        return time == null ? "null" : "\"" + time.toInstant() + "\"";
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null ? fallback : value;
    }
}
