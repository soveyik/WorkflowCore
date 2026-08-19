package com.workflowcore.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.workflowcore.context.ExecutionContext;
import com.workflowcore.demo.steps.*;
import com.workflowcore.engine.SagaOrchestrator;
import com.workflowcore.engine.Workflow;
import com.workflowcore.model.WorkflowResult;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * Embedded HTTP REST Server using JDK {@link HttpServer}.
 * Serves static web assets and REST API endpoints for workflow execution.
 */
public class WorkflowServer {

    private final int port;
    private final String staticWebDir;
    private HttpServer server;

    public WorkflowServer(int port, String staticWebDir) {
        this.port = port;
        this.staticWebDir = staticWebDir;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", new StaticFileHandler(staticWebDir));
        server.createContext("/api/execute", new ExecuteWorkflowHandler());
        server.createContext("/api/workflows", new WorkflowsHandler());
        server.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
        server.start();
        System.out.println("--------------------------------------------------------------------");
        System.out.println("[INFO] WorkflowServer - Dashboard running on http://localhost:" + port);
        System.out.println("--------------------------------------------------------------------");
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    static class StaticFileHandler implements HttpHandler {
        private final String webDir;

        public StaticFileHandler(String webDir) {
            this.webDir = webDir;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String uriPath = exchange.getRequestURI().getPath();
            if (uriPath.equals("/")) {
                uriPath = "/index.html";
            }

            Path filePath = Paths.get(webDir, uriPath);
            if (!Files.exists(filePath) || Files.isDirectory(filePath)) {
                String response = "404 Not Found";
                exchange.sendResponseHeaders(404, response.length());
                OutputStream os = exchange.getResponseBody();
                os.write(response.getBytes(StandardCharsets.UTF_8));
                os.close();
                return;
            }

            String contentType = "text/html; charset=utf-8";
            if (uriPath.endsWith(".css")) {
                contentType = "text/css; charset=utf-8";
            } else if (uriPath.endsWith(".js")) {
                contentType = "application/javascript; charset=utf-8";
            } else if (uriPath.endsWith(".json")) {
                contentType = "application/json; charset=utf-8";
            } else if (uriPath.endsWith(".png")) {
                contentType = "image/png";
            }

            byte[] fileBytes = Files.readAllBytes(filePath);
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, fileBytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(fileBytes);
            os.close();
        }
    }

    static class WorkflowsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String json = """
                {
                  "workflows": [
                    {
                      "id": "ecommerce-order",
                      "name": "E-Commerce Order Pipeline",
                      "description": "Payment -> Inventory -> Parallel(Invoice, Notification) -> Shipping",
                      "steps": [
                        {"id": "PaymentStep", "name": "Payment Deduction", "type": "sequential"},
                        {"id": "InventoryStep", "name": "Warehouse Inventory Reservation", "type": "sequential"},
                        {
                          "id": "Parallel-Billing-Notification",
                          "name": "Billing & Notification",
                          "type": "parallel",
                          "subSteps": [
                            {"id": "InvoiceStep", "name": "Accounting Invoice Generation"},
                            {"id": "NotificationStep", "name": "Customer Dispatch SMS/Email"}
                          ]
                        },
                        {"id": "ShippingStep", "name": "Courier Shipping Dispatch", "type": "sequential"}
                      ]
                    }
                  ]
                }
                """;

            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, bytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(bytes);
            os.close();
        }
    }

    static class ExecuteWorkflowHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(450, -1);
                return;
            }

            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            boolean simulateFailure = body.contains("\"type\":\"failure\"") || body.contains("failure");

            ExecutionContext context = new ExecutionContext();
            context.put("customerBalance", 500.0);
            context.put("stock_LAPTOP-PRO-15", 10);

            Workflow workflow = Workflow.builder(simulateFailure ? "E-Commerce Order Pipeline (Failure & Rollback)" : "E-Commerce Order Pipeline (Success)")
                    .step(new PaymentStep(150.00))
                    .step(new InventoryStep("LAPTOP-PRO-15", 1))
                    .thenParallel("Parallel-Billing-Notification",
                            new InvoiceStep(),
                            new NotificationStep(simulateFailure ? "bob@example.com" : "alice@example.com")
                    )
                    .step(new ShippingStep(simulateFailure))
                    .build();

            SagaOrchestrator orchestrator = new SagaOrchestrator();
            WorkflowResult result = orchestrator.execute(workflow, context);

            String jsonResponse = String.format(Locale.US, """
                {
                  "workflowName": "%s",
                  "isSuccess": %b,
                  "finalState": "%s",
                  "summaryMessage": "%s",
                  "simulateFailure": %b,
                  "context": {
                    "customerBalance": %.2f,
                    "stock_LAPTOP_PRO_15": %d,
                    "invoiceStatus": "%s",
                    "notificationStatus": "%s",
                    "trackingId": "%s"
                  }
                }
                """,
                    workflow.getName(),
                    result.isSuccess(),
                    result.getFinalState().name(),
                    escapeJson(result.getSummaryMessage()),
                    simulateFailure,
                    context.getOrDefault("customerBalance", 0.0),
                    context.getOrDefault("stock_LAPTOP-PRO-15", 0),
                    context.getOrDefault("invoiceStatus", "N/A"),
                    context.getOrDefault("notificationStatus", "N/A"),
                    context.getOrDefault("trackingId", "N/A")
            );

            byte[] responseBytes = jsonResponse.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, responseBytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(responseBytes);
            os.close();
        }
    }

    private static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    private static String escapeJson(String input) {
        if (input == null) return "";
        return input.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", " ")
                    .replace("\r", "");
    }
}
