package com.turing.advancedse8.tdd.webserver;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.ConnectException;
import java.net.Socket;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class WebServerTest {

	private static final String HOST = "localhost";

	private WebServer server;

	@BeforeEach
	void setUp() {
		server = new WebServer();
	}

	@AfterEach
	void tearDown() throws IOException {
		server.shutdown();
	}

	@Test
	void testServerIsRunningAfterStart() throws IOException {
		server.start();

		assertTrue(server.isRunning());
	}

	@Test
	void testServerIsNotRunningAfterShutdown() throws IOException {
		server.start();
		server.shutdown();

		assertFalse(server.isRunning());
	}

	@Test
	void testClientCanConnectAfterStart() throws IOException {
		server.start();

		try (Socket client = new Socket(HOST, WebServer.PORT)) {
			assertTrue(client.isConnected());
		}
	}

	@Test
	void testClientCannotConnectAfterShutdown() throws IOException {
		server.start();
		server.shutdown();

		assertThrows(ConnectException.class, () -> new Socket(HOST, WebServer.PORT));
	}
}
