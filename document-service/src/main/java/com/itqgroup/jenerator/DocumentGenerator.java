package com.itqgroup.jenerator;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.atomic.AtomicInteger;

public class DocumentGenerator {

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: java DocumentGenerator <number_of_documents>");
            return;
        }

        int n = Integer.parseInt(args[0]);
        System.out.println("Starting generation of " + n + " documents...");

        HttpClient client = HttpClient.newHttpClient();
        AtomicInteger successCount = new AtomicInteger();

        long startTime = System.currentTimeMillis();

        for (int i = 0; i < n; i++) {
            try {
                String json = String.format(
                        "{\"title\":\"Document %d\",\"author\":\"author%d@example.com\",\"initiator\":\"system\"}",
                        i + 1, i + 1
                );

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create("http://localhost:8080/api/documents"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(json))
                        .build();

                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    successCount.incrementAndGet();
                }

                if ((i + 1) % 100 == 0) {
                    System.out.printf("Created %d/%d documents (%.1f%%)\n",
                            i + 1, n, (i + 1) * 100.0 / n);
                }

                // Небольшая пауза, чтобы не перегружать сервер
                Thread.sleep(10);

            } catch (Exception e) {
                System.err.println("Error creating document " + (i + 1) + ": " + e.getMessage());
            }
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        System.out.println("\nGeneration completed!");
        System.out.println("Successfully created: " + successCount.get() + "/" + n);
        System.out.println("Total time: " + (duration / 1000.0) + " seconds");
        System.out.println("Average time per document: " + (duration / (double) n) + " ms");
    }
}