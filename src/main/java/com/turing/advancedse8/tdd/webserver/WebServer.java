package com.turing.advancedse8.tdd.webserver;

import java.io.IOException;
import java.net.ServerSocket;

public class WebServer {

	static final int PORT = 8000;

	private ServerSocket serverSocket;
	private boolean running;

	public void start() throws IOException {
		serverSocket = new ServerSocket(PORT);
		running = true;
	}

	// Safe to call twice, or before start().
	public void shutdown() throws IOException {
		running = false;
		if (serverSocket != null) {
			serverSocket.close();
		}
	}

	public boolean isRunning() {
		return running;
	}
}
