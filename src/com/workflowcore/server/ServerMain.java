package com.workflowcore.server;

import java.io.File;

/**
 * Runnable entry point to start the WorkflowCore Embedded HTTP REST Web Server.
 */
public class ServerMain {

    public static void main(String[] args) {
        int port = 8080;
        String webDir = "web";

        File webFolder = new File(webDir);
        if (!webFolder.exists()) {
            System.out.println("Creating static web directory: " + webFolder.getAbsolutePath());
            webFolder.mkdirs();
        }

        try {
            WorkflowServer server = new WorkflowServer(port, webDir);
            server.start();

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\n[WorkflowServer] Shutting down server...");
                server.stop();
            }));

        } catch (Exception e) {
            System.err.println("Failed to start WorkflowServer: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
