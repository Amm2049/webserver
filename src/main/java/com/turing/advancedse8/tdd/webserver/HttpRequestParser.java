package com.turing.advancedse8.tdd.webserver;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

public class HttpRequestParser {

	private static final String CONTENT_LENGTH = "Content-Length";
	private static final String CONTENT_TYPE = "Content-Type";
	private static final String FORM_CONTENT_TYPE = "application/x-www-form-urlencoded";

	public HttpRequest parse(InputStream in) {
		HttpRequest request = new HttpRequest();
		DataInputStream dIn = new DataInputStream(in);

		try {
			parseRequestLine(request, dIn);
			parseHeaders(request, dIn);
			parseBody(request, dIn);
		} catch (IOException e) {
			e.printStackTrace();
		}

		return request;
	}

	// Example: GET /home HTTP/1.1
	private void parseRequestLine(HttpRequest request, DataInputStream dIn) throws IOException {
		String requestLine = dIn.readLine();
		String[] requestLineData = requestLine.split(" ");
		if (requestLineData.length != 3) {
			throw new IllegalArgumentException("Invalid request line: " + requestLine);
		}

		request.setHttpMethod(requestLineData[0]);
		request.setUrl(requestLineData[1]);
		request.setHttpVersion(requestLineData[2]);
	}

	// One header per line, until the blank line. Example: Host: localhost
	private void parseHeaders(HttpRequest request, DataInputStream dIn) throws IOException {
		String line;
		while (!(line = dIn.readLine()).equals("")) {
			String[] headerData = line.split(": ");
			request.addHeader(headerData[0], headerData[1]);
		}
	}

	// Content-Length tells us how many bytes to read. No Content-Length means no body.
	private void parseBody(HttpRequest request, DataInputStream dIn) throws IOException {
		String contentLength = request.getHeader(CONTENT_LENGTH);
		if (contentLength != null) {
			byte[] bytes = new byte[Integer.parseInt(contentLength)];
			dIn.readFully(bytes); // waits for the whole body, read() may stop early

			request.setBody(new String(bytes));
			parseFormVariables(request);
		}
	}

	// Example: a=2&b=3
	private void parseFormVariables(HttpRequest request) {
		if (FORM_CONTENT_TYPE.equals(request.getHeader(CONTENT_TYPE))) {
			for (String variable : request.getBody().split("&")) {
				String[] data = variable.split("=", 2);
				String value = data.length == 2 ? data[1] : "";
				request.setFormVariable(data[0], value);
			}
		}
	}
}
