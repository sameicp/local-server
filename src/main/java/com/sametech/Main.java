package com.sametech;

import com.sametech.handler.Authenticated;
import com.sametech.handler.Login;
import com.sametech.handler.Registration;
import com.sametech.models.SessionState;
import com.sametech.models.UserSession;
import com.sametech.repo.PostgresUserRepository;
import com.sametech.repo.interfaces.UserRepository;
import com.sametech.router.RequestRouter;
import com.sametech.service.QuoteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.channels.*;
import java.util.*;
import java.util.concurrent.*;
import java.nio.ByteBuffer;
import java.net.InetSocketAddress;

public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);
    private static final int PORT = 5050;
    private static Selector selector;

    private static final QuoteService quoteService = new QuoteService();
    private static final UserRepository userRepository = new PostgresUserRepository();
    private static final Registration registrationHandler = new Registration(userRepository);
    private static final Login loginHandler = new Login(userRepository);
    private static final Authenticated authenticatedHandler = new Authenticated(userRepository, quoteService);
    private static final RequestRouter router = new RequestRouter(registrationHandler, loginHandler, authenticatedHandler);

    static void main() throws IOException {
        selector = Selector.open();
        var serverChannel = ServerSocketChannel.open();
        serverChannel.bind(new InetSocketAddress(PORT), 1000);
        serverChannel.configureBlocking(false);
        serverChannel.register(selector, SelectionKey.OP_ACCEPT);

        log.info("Server started on address: {}", serverChannel.getLocalAddress());
        while (true) {
            try {
                selector.select();
                Set<SelectionKey> selectedKeys = selector.selectedKeys();
                Iterator<SelectionKey> iter = selectedKeys.iterator();
                while (iter.hasNext()) {
                    SelectionKey key = iter.next();
                    iter.remove();
                    try {
                        if (!key.isValid()) continue;
                        if (key.isAcceptable()) handleAccept(serverChannel);
                        else if (key.isWritable()) handleResponse(key);
                        else if (key.isReadable()) handleRequest(key);
                    } catch (IOException e) {
                        log.error("Client Error: {}", e.getMessage());
                        closeKey(key);
                    }
                }
            } catch (Exception e) {
                log.error("Critical Server Error: {}",e.getMessage());
            }
        }
    }

    private static void handleAccept(ServerSocketChannel server) throws IOException {
        SocketChannel client = server.accept();
        if (client == null) return;
        client.configureBlocking(false);

        UserSession session = new UserSession();
        session.state = SessionState.AWAITING_MENU_CHOICE;
        SelectionKey key = client.register(selector, SelectionKey.OP_READ, session);
        var menu = """
                
                Welcome to SameTech Co.
                1. Register
                2. Login
                Enter->""";
        sendResponse(key,menu);
        log.info("New session started for: {}", client.getRemoteAddress());
    }

    private static void handleResponse(SelectionKey key)
            throws IOException {
        var client = (SocketChannel) key.channel();
        var session = (UserSession) key.attachment();
        if (session == null) {
            key.interestOps(SelectionKey.OP_READ);
            return;
        }

        ByteBuffer buffer = session.pendingWrite;
        if (buffer == null) {
            key.interestOps(SelectionKey.OP_READ);
            return;
        }
        client.write(buffer);

        if (!buffer.hasRemaining()) {
            session.pendingWrite = null;
            key.interestOps(SelectionKey.OP_READ);
        } else {
            key.interestOps(SelectionKey.OP_WRITE);
        }
    }

    private static void handleRequest(SelectionKey key) throws IOException {
        var client = (SocketChannel) key.channel();
        var session = (UserSession) key.attachment();
        if (session == null) {
            closeKey(key);
            return;
        }

        ByteBuffer buffer = session.readBuffer;
        int byteRead = client.read(buffer);
        if (byteRead == 0) return;
        if (byteRead == -1) {
            closeKey(key);
            return;
        }

        buffer.flip();
        String input = StandardCharsets.UTF_8.decode(buffer).toString().trim();
        buffer.clear();

        if ("exit".equals(input)) {
            closeKey(key);
            return;
        }
        router.route(session, input, message -> sendResponse(key, message));
    }

    private static void sendResponse(SelectionKey key, String message) {
        var session = (UserSession) key.attachment();
        if (session == null) return;
        ByteBuffer encode = StandardCharsets.UTF_8.encode(message);

        if (session.pendingWrite == null) {
            session.pendingWrite = encode;
        } else {
            ByteBuffer combined = ByteBuffer.allocate(session.pendingWrite.remaining() + encode.remaining());
            combined.put(session.pendingWrite);
            combined.put(encode);
            combined.flip();
            session.pendingWrite = combined;
        }
        key.interestOps(SelectionKey.OP_WRITE);
        selector.wakeup();
    }

    private static void closeKey(SelectionKey key) {
        try {
            SocketChannel client = (SocketChannel) key.channel();
            key.cancel();
            log.info("Session terminated for {} ", client.getRemoteAddress());
            if (key.channel() != null) key.channel().close();
        } catch (IOException e) {
            log.warn("Error closing channel: {}", e.getMessage());
        }
    }
}
