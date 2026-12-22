package com.example.javaee;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Registra il segnale di uno schermo autorizzato (vedi AccessKey). Accetta solo impianti esistenti
 * e un segnale ogni pochi secondi: nemmeno uno schermo guasto può riempire il database.
 */
@WebServlet("/DataLoggingServlet")
public class DataLoggingServlet extends HttpServlet {

    private static final int MIN_SECONDS = 5;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        int impianto;
        int palinsesto;
        int cartellone;
        int durata;
        try {
            impianto = positive(request, "idImpianto");
            palinsesto = positive(request, "idPalinsesto");
            cartellone = positive(request, "idCartellone");
            durata = positive(request, "durata");
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Parametri non validi");
            return;
        }
        if (durata > 86400) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Durata non valida");
            return;
        }

        try (Connection conn = Db.connect()) {
            try (PreparedStatement known = conn.prepareStatement("SELECT 1 FROM impianti WHERE idimpianto = ?")) {
                known.setInt(1, impianto);
                try (ResultSet rs = known.executeQuery()) {
                    if (!rs.next()) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND, "Impianto sconosciuto");
                        return;
                    }
                }
            }
            try (PreparedStatement insert = conn.prepareStatement(
                    "INSERT INTO segnalazioni (idimpianto, idpalinsesto, idcartellone, durata, timestamp) "
                            + "SELECT ?, ?, ?, ?, CURRENT_TIMESTAMP FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM segnalazioni "
                            + "WHERE idimpianto = ? AND timestamp > CURRENT_TIMESTAMP - INTERVAL ? SECOND)")) {
                insert.setInt(1, impianto);
                insert.setInt(2, palinsesto);
                insert.setInt(3, cartellone);
                insert.setInt(4, durata);
                insert.setInt(5, impianto);
                insert.setInt(6, MIN_SECONDS);
                if (insert.executeUpdate() == 0) {
                    response.sendError(429, "Segnale già ricevuto");
                }
            }
        } catch (SQLException e) {
            log("Segnale non registrato", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Segnale non registrato");
        }
    }

    private static int positive(HttpServletRequest request, String name) {
        int value = Integer.parseInt(request.getParameter(name));
        if (value <= 0) {
            throw new NumberFormatException(name);
        }
        return value;
    }
}
