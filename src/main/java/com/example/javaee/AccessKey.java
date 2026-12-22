package com.example.javaee;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Schermi, mappa e segnali sono riservati. Con la variabile CHIAVE_SCHERMI, ogni schermo apre una volta la sua
 * pagina aggiungendo ?chiave=...: la chiave sparisce dall'indirizzo e al suo posto resta un cookie.
 * Senza CHIAVE_SCHERMI l'applicazione risponde solo al computer su cui gira. Agli altri dice "non trovato".
 */
@WebFilter("/*")
public class AccessKey implements Filter {

    private static final String COOKIE = "schermo";
    private static final int LIMIT = 5;
    private static final int MAX_PER_ADDRESS = 50;
    private static final Duration WINDOW = Duration.ofMinutes(15);

    private final Map<String, Deque<Instant>> wrong = new ConcurrentHashMap<>();
    private FilterConfig config;
    private String key;
    private String pass;

    @Override
    public void init(FilterConfig config) throws ServletException {
        this.config = config;
        key = System.getenv("CHIAVE_SCHERMI");
        if (key == null || key.isBlank()) {
            key = null;
            config.getServletContext().log("CHIAVE_SCHERMI non impostata: rispondo solo a questo computer.");
        } else if (key.length() < 16) {
            throw new ServletException("CHIAVE_SCHERMI deve avere almeno 16 caratteri");
        } else {
            pass = sha256("cookie:" + key);
        }
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String given = request.getParameter("chiave");
        if (key != null && given != null && "GET".equals(request.getMethod())) {
            if (!blocked(request.getRemoteAddr()) && same(given, key)) {
                response.addHeader("Set-Cookie", COOKIE + "=" + pass + "; Path=" + request.getContextPath() + "/; Max-Age="
                        + Duration.ofDays(365).toSeconds() + "; HttpOnly; SameSite=Strict" + (request.isSecure() ? "; Secure" : ""));
                response.sendRedirect(request.getRequestURI().replaceFirst("^/+", "/"));
                return;
            }
            record(request.getRemoteAddr());
        } else if (allowed(request)) {
            chain.doFilter(request, response);
            return;
        }
        response.sendError(HttpServletResponse.SC_NOT_FOUND);
    }

    private boolean allowed(HttpServletRequest request) throws IOException {
        if ("cross-site".equals(request.getHeader("Sec-Fetch-Site")) && !"GET".equals(request.getMethod())) {
            return false; // Un altro sito non può mandare segnali dal browser di chi è autorizzato
        }
        if (key == null) {
            // Con un proxy sullo stesso computer ogni visita sembrerebbe locale
            return request.getHeader("X-Forwarded-For") == null && request.getHeader("Forwarded") == null
                    && InetAddress.getByName(request.getRemoteAddr()).isLoopbackAddress();
        }
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (COOKIE.equals(cookie.getName()) && same(cookie.getValue(), pass)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean blocked(String address) {
        Instant limit = Instant.now().minus(WINDOW);
        for (String each : wrong.keySet()) {
            wrong.computeIfPresent(each, (k, times) -> {
                times.removeIf(limit::isAfter);
                return times.isEmpty() ? null : times;
            });
        }
        int[] size = {0};
        wrong.computeIfPresent(address, (k, times) -> {
            size[0] = times.size();
            return times;
        });
        return size[0] >= LIMIT;
    }

    private void record(String address) {
        wrong.compute(address, (k, times) -> {
            Deque<Instant> list = times == null ? new ArrayDeque<>() : times;
            if (list.size() < MAX_PER_ADDRESS) {
                list.addLast(Instant.now());
                if (list.size() == LIMIT + 1) {
                    config.getServletContext().log("AVVISO: più di " + LIMIT + " chiavi sbagliate dall'indirizzo " + address);
                }
            }
            return list;
        });
    }

    /** Confronto a tempo costante: la durata della risposta non dice quante lettere sono giuste. */
    private static boolean same(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256(String text) throws ServletException {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new ServletException(e);
        }
    }
}
