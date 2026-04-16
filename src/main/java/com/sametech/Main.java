package com.sametech;

import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.net.InetSocketAddress;
import java.io.IOException;
import java.util.Set;
import java.util.Iterator;
import java.util.concurrent.*;
import java.time.LocalDateTime;
//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    private static Selector selector;
    // private static final ExecutorService service = Executors.newFixedThreadPool(10);
    // private static final ExecutorService service = Executors.newVirtualThreadPerTaskExecutor();
    private static final ExecutorService service = Executors.newSingleThreadExecutor();

    public static void main(String[] args) throws IOException {
        selector = Selector.open();
        ServerSocketChannel serverChannel = ServerSocketChannel.open();

        serverChannel.bind(new InetSocketAddress("0.0.0.0", 5050));
        serverChannel.configureBlocking(false);
        serverChannel.register(selector, SelectionKey.OP_ACCEPT);

        IO.println("Server started on port " + 5050);
        while (true) {
            try {
                selector.select();
                Set<SelectionKey> selectedKeys = selector.selectedKeys();
                Iterator<SelectionKey> iter = selectedKeys.iterator();

                while (iter.hasNext()) {
                    SelectionKey key = iter.next();
                    iter.remove();

                    try {
                        if (key.isAcceptable()) handleAccept(serverChannel);
                        else if (key.isReadable()) handleRequest(key);
                        else if (key.isWritable()) handleResponse(key);
                    } catch (IOException e) {
                        IO.println("Client Error: " + e.getMessage());
                        key.cancel();
                        if (key.channel() != null) key.channel().close();
                    }
                }
            } catch (Exception e) {
                IO.println("Critical Server Error: " + e.getMessage());
            }
        }
    }

    private static void handleAccept(ServerSocketChannel server) throws IOException {
        SocketChannel client = server.accept();
        client.configureBlocking(false);
        client.register(selector, SelectionKey.OP_READ);
        IO.println("Accepted connection from: " + client.getRemoteAddress());
    }

    private static void handleRequest(SelectionKey key) throws IOException {
        SocketChannel client = (SocketChannel) key.channel();
        ByteBuffer buffer = ByteBuffer.allocate(256);
        int bytesRead = client.read(buffer);

        if (bytesRead == -1) client.close();
        else {
            String message = new String(buffer.array()).trim();
            String[] parts = message.split(",");
            if (parts.length < 2) {
                sendResponse(key, "Error: use format 'Name, number' \n");
                return;
            }
            String name = parts[0].trim();
            String phone = parts[1].trim();
            service.submit(() -> {
                saveToFile(name, phone);
                sendResponse(key, "Data save for " + name + "\n");
            });
        }
    }

    private static void saveToFile(String name, String phone) {
        String entry = String.format("Name: %s | Phonenumber: %s | Timestamp: %s%n", name, phone, LocalDateTime.now());
        try {
            Files.write(Paths.get("clients.txt"), entry.getBytes(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            IO.println("File updated: " + name);
        } catch (IOException e) {
            IO.println("Error: " + e.getMessage());
        }
    }

    private static void sendResponse(SelectionKey key, String message) {
        key.attach(ByteBuffer.wrap(message.getBytes()));
        key.interestOps(SelectionKey.OP_WRITE);
        selector.wakeup();
    }

    private static void handleResponse(SelectionKey key) throws IOException {
        ByteBuffer buffer;
        try (SocketChannel client = (SocketChannel) key.channel()) {
            buffer = (ByteBuffer) key.attachment();

            if (buffer.hasRemaining()) {
                client.write(buffer);
            }
        }

        if (!buffer.hasRemaining()) {
            key.interestOps(SelectionKey.OP_READ);
            key.attach(null);
        }
    }

}
