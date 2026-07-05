package banking.web;

import banking.exceptions.InsufficientFundsException;
import banking.exceptions.InvalidAmountException;
import banking.model.Account;
import banking.model.CreditAccount;
import banking.model.Transaction;
import banking.service.Bank;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Serves both the static front-end (public/) and a small JSON API
 * (/api/accounts...) backed directly by the existing Bank/Account model --
 * no framework, so `java -cp bin banking.web.WebMain` is all it takes to run.
 */
public class WebServer {
    private final Bank bank = new Bank();
    private final HttpServer server;
    private final Path publicDir;

    public WebServer(int port, Path publicDir) throws IOException {
        this.publicDir = publicDir;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/accounts", this::handleAccounts);
        server.createContext("/", this::handleStatic);
    }

    public void start() {
        server.start();
    }

    // -----------------------------------------------------------------
    // Static file serving
    // -----------------------------------------------------------------
    private void handleStatic(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";

        Path filePath = publicDir.resolve(path.substring(1)).normalize();
        if (!filePath.startsWith(publicDir) || !Files.exists(filePath) || Files.isDirectory(filePath)) {
            respondText(exchange, 404, "text/plain", "Not found: " + path);
            return;
        }

        String contentType = guessContentType(filePath.toString());
        byte[] bytes = Files.readAllBytes(filePath);
        exchange.getResponseHeaders().add("Content-Type", contentType);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private String guessContentType(String filename) {
        if (filename.endsWith(".html")) return "text/html; charset=utf-8";
        if (filename.endsWith(".css")) return "text/css; charset=utf-8";
        if (filename.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (filename.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }

    // -----------------------------------------------------------------
    // API routing
    // -----------------------------------------------------------------
    private void handleAccounts(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath(); // e.g. /api/accounts/CR-1001/deposit
        String method = exchange.getRequestMethod();
        String[] parts = path.replaceFirst("^/api/accounts/?", "").split("/");
        // parts[0] = accNum (or "" if listing), parts[1] = action (deposit/withdraw/history), if present

        try {
            if (path.equals("/api/accounts") || path.equals("/api/accounts/")) {
                if (method.equals("GET")) {
                    listAccounts(exchange);
                } else if (method.equals("POST")) {
                    createAccount(exchange);
                } else {
                    respondError(exchange, 405, "Method not allowed");
                }
                return;
            }

            if (parts.length == 1 && !parts[0].isEmpty()) {
                if (method.equals("GET")) {
                    getAccount(exchange, parts[0]);
                    return;
                }
            }

            if (parts.length == 2) {
                String accNum = parts[0];
                String action = parts[1];
                if (method.equals("POST") && action.equals("deposit")) {
                    deposit(exchange, accNum);
                    return;
                }
                if (method.equals("POST") && action.equals("withdraw")) {
                    withdraw(exchange, accNum);
                    return;
                }
                if (method.equals("GET") && action.equals("history")) {
                    getHistory(exchange, accNum);
                    return;
                }
            }

            respondError(exchange, 404, "Unknown endpoint: " + path);
        } catch (Exception e) {
            respondError(exchange, 500, "Server error: " + e.getMessage());
        }
    }

    private void listAccounts(HttpExchange exchange) throws IOException {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Account acc : bank.getAllAccounts().values()) {
            if (!first) sb.append(",");
            first = false;
            sb.append(accountJson(acc));
        }
        sb.append("]");
        respondJson(exchange, 200, sb.toString());
    }

    private void createAccount(HttpExchange exchange) throws IOException {
        Map<String, String> body = JsonUtil.parseFlatObject(readBody(exchange));
        String holderName = body.getOrDefault("holderName", "").trim();
        double openingBalance = parseDoubleOr(body.get("openingBalance"), 0);
        double creditLimit = parseDoubleOr(body.get("creditLimit"), 0);

        if (holderName.isEmpty()) {
            respondError(exchange, 400, "Holder name is required.");
            return;
        }
        if (creditLimit < 0) {
            respondError(exchange, 400, "Credit limit cannot be negative.");
            return;
        }

        CreditAccount acc = bank.openCreditAccount(holderName, openingBalance, creditLimit);
        respondJson(exchange, 201, accountJson(acc));
    }

    private void getAccount(HttpExchange exchange, String accNum) throws IOException {
        Account acc = bank.getAccount(accNum);
        if (acc == null) {
            respondError(exchange, 404, "No account found: " + accNum);
            return;
        }
        respondJson(exchange, 200, accountJson(acc));
    }

    private void deposit(HttpExchange exchange, String accNum) throws IOException {
        Account acc = bank.getAccount(accNum);
        if (acc == null) {
            respondError(exchange, 404, "No account found: " + accNum);
            return;
        }
        Map<String, String> body = JsonUtil.parseFlatObject(readBody(exchange));
        double amount = parseDoubleOr(body.get("amount"), -1);
        try {
            acc.deposit(amount);
            respondJson(exchange, 200, accountJson(acc));
        } catch (InvalidAmountException e) {
            respondError(exchange, 400, e.getMessage());
        }
    }

    private void withdraw(HttpExchange exchange, String accNum) throws IOException {
        Account acc = bank.getAccount(accNum);
        if (acc == null) {
            respondError(exchange, 404, "No account found: " + accNum);
            return;
        }
        Map<String, String> body = JsonUtil.parseFlatObject(readBody(exchange));
        double amount = parseDoubleOr(body.get("amount"), -1);
        try {
            acc.withdraw(amount);
            respondJson(exchange, 200, accountJson(acc));
        } catch (InvalidAmountException | InsufficientFundsException e) {
            respondError(exchange, 400, e.getMessage());
        }
    }

    private void getHistory(HttpExchange exchange, String accNum) throws IOException {
        Account acc = bank.getAccount(accNum);
        if (acc == null) {
            respondError(exchange, 404, "No account found: " + accNum);
            return;
        }
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Transaction t : acc.getHistory()) {
            if (!first) sb.append(",");
            first = false;
            Map<String, String> fields = new LinkedHashMap<>();
            fields.put("type", JsonUtil.str(t.getType()));
            fields.put("amount", JsonUtil.num(t.getAmount()));
            fields.put("balanceAfter", JsonUtil.num(t.getResultingBalance()));
            fields.put("timestamp", JsonUtil.str(t.getFormattedTimestamp()));
            sb.append(JsonUtil.object(fields));
        }
        sb.append("]");
        respondJson(exchange, 200, sb.toString());
    }

    // -----------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------
    private String accountJson(Account acc) {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("accountNumber", JsonUtil.str(acc.getAccountNumber()));
        fields.put("holderName", JsonUtil.str(acc.getHolderName()));
        fields.put("balance", JsonUtil.num(acc.getBalance()));
        if (acc instanceof CreditAccount ca) {
            fields.put("creditLimit", JsonUtil.num(ca.getCreditLimit()));
            fields.put("availableCredit", JsonUtil.num(ca.getAvailableCredit()));
        }
        return JsonUtil.object(fields);
    }

    private double parseDoubleOr(String raw, double fallback) {
        if (raw == null) return fallback;
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes());
    }

    private void respondJson(HttpExchange exchange, int status, String json) throws IOException {
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        byte[] bytes = json.getBytes();
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void respondError(HttpExchange exchange, int status, String message) throws IOException {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("error", JsonUtil.str(message));
        respondJson(exchange, status, JsonUtil.object(fields));
    }

    private void respondText(HttpExchange exchange, int status, String contentType, String text) throws IOException {
        exchange.getResponseHeaders().add("Content-Type", contentType);
        byte[] bytes = text.getBytes();
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
