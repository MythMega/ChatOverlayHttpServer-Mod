package fr.jmdev.servercontrol.http;

import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;

/**
 * Shared HTTP utility helpers: CORS headers and empty responses.
 */
public final class HttpUtil {

    private HttpUtil() {}

    /**
     * Adds permissive CORS headers to every response so that browser-based
     * clients (dashboards, extensions, etc.) can call the API without restrictions.
     */
    public static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin",  "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Accept, X-Requested-With, Authorization");
        exchange.getResponseHeaders().set("Access-Control-Max-Age",       "86400");
    }

    /**
     * Sends an HTTP response with no body.
     *
     * @param exchange    The current exchange.
     * @param statusCode  HTTP status code to send.
     */
    public static void sendEmpty(HttpExchange exchange, int statusCode) throws IOException {
        exchange.sendResponseHeaders(statusCode, -1);
        exchange.close();
    }
}
