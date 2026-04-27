package com.sametech;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.*;
import java.nio.channels.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.*;
import java.nio.ByteBuffer;
import java.net.InetSocketAddress;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);
    private static Selector selector;
    private static final BlockingQueue<String> dataQueue =
            new LinkedBlockingQueue<>();
    private static final int BATCH_SIZE = 100;
    private static final int PORT = 5050;

    static {
        Thread writerThread = new Thread(Main::processBatches);
        writerThread.setDaemon(true);
        writerThread.start();
    }

    public static void main(String[] args) throws IOException {
        selector = Selector.open();
        var serverChannel = ServerSocketChannel.open();
        serverChannel.bind(new InetSocketAddress(PORT), 1000);
        serverChannel.configureBlocking(false);
        serverChannel.register(selector, SelectionKey.OP_ACCEPT);
        log.info("Server started on address: " + serverChannel.getLocalAddress());

        while (true) {
            try {
                selector.select();
                Set<SelectionKey> selectedKeys = selector.selectedKeys();
                Iterator<SelectionKey> iter = selectedKeys.iterator();

                while (iter.hasNext()) {
                    SelectionKey key = iter.next();
                    log.info("Selected key: " + key);
                    iter.remove();

                    try {
                        if (key.isAcceptable()) handleAccept(serverChannel);
                        else if (key.isReadable()) handleRequest(key);
                        else if (key.isWritable()) handleResponse(key);
                    } catch (IOException e) {
                        log.error("Client Error: " + e.getMessage());
                        key.cancel();
                        if (key.channel() != null) key.channel().close();
                    }
                }
            } catch (Exception e) {
                log.error("Critical Server Error: " + e.getMessage());
            }
        }
    }

    private static void handleAccept(ServerSocketChannel server) throws IOException {
        var welcomeMessage = "Welcome to the Sametech Server!\n";
        SocketChannel client = server.accept();
        ByteBuffer buffer = ByteBuffer.wrap(welcomeMessage.getBytes());
        client.write(buffer);
        client.configureBlocking(false);
        client.register(selector, SelectionKey.OP_READ);
        log.info("Accepted connection from: " + client.getRemoteAddress());
    }

    private static void handleResponse(SelectionKey key)
            throws IOException {
        var client = (SocketChannel) key.channel();
        var buffer = (ByteBuffer) key.attachment();
        log.info("Received Response: " + new String(buffer.array()));

        if (buffer.hasRemaining()) {
            client.write(buffer);
        }
        if (!buffer.hasRemaining()) {
            key.interestOps(SelectionKey.OP_READ);
            key.attach(null);
        }
    }

    private static void handleRequest(SelectionKey key)
            throws IOException {
        var client = (SocketChannel) key.channel();
        var buffer = ByteBuffer.allocate(256);
        int byteRead = client.read(buffer);
        log.info("Byte read: " + byteRead);
        var message = new String(buffer.array()).trim();
        log.info("Received request: " + message);

        if ("bye".equals(message)) {
            log.info("Closing connection: " + client.getRemoteAddress());
            client.close();
        } else {
            String[] nameAndPhoneNumber = message.split(",");
            log.info("Count: " + nameAndPhoneNumber.length);
            if (nameAndPhoneNumber.length < 2) {
                try {
                    Thread.sleep(1_000);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                sendResponse(key, "Error: use format 'Name, PhoneNumber'\n");
                return;
            }
            dataQueue.offer(message);
            sendResponse(key, "Processing your request...\n");
        }
    }

    private static void processBatches() {
        List<String> batch = new ArrayList<>(BATCH_SIZE);
        while (true) {
            try {
                var firstItem = dataQueue.take();
                batch.add(firstItem);
                dataQueue.drainTo(batch, BATCH_SIZE - 1);
                saveBatchToDb(batch);
                batch.clear();
            } catch (SQLException | InterruptedException e) {
                log.error("Error: " + e.getMessage());
            }
        }
    }

    private static void saveBatchToFile(List<String> batch)
            throws IOException {
        var sb = new StringBuilder();
        for (var entry : batch) {
            sb.append(entry).append(System.lineSeparator());
        }
        Files.write(Paths.get("clients.txt"), sb.toString().getBytes(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        IO.println("Batch flushed: Records saved " + batch.size());
    }

    private static void saveBatchToDb(List<String> batch) throws SQLException {
        String sql = "INSERT INTO clients (name, phone) VALUES (?, ?)";

        try (Connection conn = PostgresManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            conn.setAutoCommit(false); // Start Transaction

            for (var task : batch) {
                String[] parts = task.split(",");
                if (parts.length >= 2) {
                    pstmt.setString(1, parts[0].trim());
                    pstmt.setString(2, parts[1].trim());
                    pstmt.addBatch(); // Add to the internal buffer
                }
            }

            pstmt.executeBatch(); // Send all 100+ rows in one network trip
            conn.commit();        // Finalize
            log.info("Postgres: Batch of " + batch.size() + " saved.");

        } catch (SQLException e) {
            // Log the error and re-throw to trigger your client notification logic
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    private static void sendResponse(SelectionKey key, String message) {
        key.attach(ByteBuffer.wrap(message.getBytes()));
        key.interestOps(SelectionKey.OP_WRITE);
        selector.wakeup();
    }
}
