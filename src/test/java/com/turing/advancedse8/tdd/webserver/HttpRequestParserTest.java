package com.turing.advancedse8.tdd.webserver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.SequenceInputStream;

import org.junit.jupiter.api.Test;

public class HttpRequestParserTest {

	private static final String GET = "GET";
	private static final String POST = "POST";
	private static final String HTTP_1_1 = "HTTP/1.1";

	private final HttpRequestParser parser = new HttpRequestParser();

	@Test
	void testRequestLineOfGetRequest() {
		HttpRequest request = parse("GET / HTTP/1.1\r\n"
				+ "\r\n");

		assertRequestLine(request, GET, "/");
	}

	@Test
	void testRequestLineOfPostRequest() {
		HttpRequest request = parse("POST /api HTTP/1.1\r\n"
				+ "\r\n");

		assertRequestLine(request, POST, "/api");
	}

	@Test
	void testRequestWithOneHeader() {
		HttpRequest request = parse("GET / HTTP/1.1\r\n"
				+ "Host: localhost\r\n"
				+ "\r\n");

		assertEquals("localhost", request.getHeader("Host"));
	}

	@Test
	void testRequestWithManyHeaders() {
		HttpRequest request = parse("GET / HTTP/1.1\r\n"
				+ "Content-Type: text/html\r\n"
				+ "Host: localhost\r\n"
				+ "Accept: */*\r\n"
				+ "\r\n");

		assertEquals("text/html", request.getHeader("Content-Type"));
		assertEquals("localhost", request.getHeader("Host"));
		assertEquals("*/*", request.getHeader("Accept"));
	}

	@Test
	void testRequestWithBody() {
		HttpRequest request = parse("POST /api HTTP/1.1\r\n"
				+ "Content-Length: 2\r\n"
				+ "\r\n"
				+ "{}");

		assertRequestLine(request, POST, "/api");
		assertEquals("{}", request.getBody());
	}

	@Test
	void testRequestWithoutBody() {
		HttpRequest request = parse("GET / HTTP/1.1\r\n"
				+ "Host: localhost\r\n"
				+ "\r\n");

		assertNull(request.getBody());
	}

	@Test
	void testBodyThatArrivesInTwoParts() {
		InputStream firstPart = createInputStream("POST /api HTTP/1.1\r\n"
				+ "Content-Length: 2\r\n"
				+ "\r\n"
				+ "{");
		InputStream secondPart = createInputStream("}");

		HttpRequest request = parser.parse(new SequenceInputStream(firstPart, secondPart));

		assertEquals("{}", request.getBody());
	}

	@Test
	void testFormVariables() {
		HttpRequest request = parse(createFormRequest("a=2&b=3"));

		assertEquals("2", request.getFormVariable("a"));
		assertEquals("3", request.getFormVariable("b"));
	}

	@Test
	void testEmptyFormVariable() {
		HttpRequest request = parse(createFormRequest("a=&b=3"));

		assertEquals("", request.getFormVariable("a"));
		assertEquals("3", request.getFormVariable("b"));
	}

	@Test
	void testRequestLineWithoutUrlIsInvalid() {
		assertThrows(IllegalArgumentException.class, () -> parse("GET HTTP/1.1\r\n"
				+ "\r\n"));
	}

	private HttpRequest parse(String request) {
		return parser.parse(createInputStream(request));
	}

	private InputStream createInputStream(String request) {
		return new ByteArrayInputStream(request.getBytes());
	}

	private String createFormRequest(String body) {
		return "POST / HTTP/1.1\r\n"
				+ "Content-Type: application/x-www-form-urlencoded\r\n"
				+ "Content-Length: " + body.length() + "\r\n"
				+ "\r\n"
				+ body;
	}

	private void assertRequestLine(HttpRequest request, String httpMethod, String url) {
		assertEquals(httpMethod, request.getHttpMethod());
		assertEquals(url, request.getUrl());
		assertEquals(HTTP_1_1, request.getHttpVersion());
	}
}
