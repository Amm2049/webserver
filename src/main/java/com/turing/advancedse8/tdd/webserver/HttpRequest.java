package com.turing.advancedse8.tdd.webserver;

import java.util.HashMap;
import java.util.Map;

public class HttpRequest {

	private String httpMethod;
	private String url;
	private String httpVersion;
	private String body;
	private final Map<String, String> headers = new HashMap<>();
	private final Map<String, String> formVariables = new HashMap<>();

	public String getHttpMethod() {
		return httpMethod;
	}

	public void setHttpMethod(String httpMethod) {
		this.httpMethod = httpMethod;
	}

	public String getUrl() {
		return url;
	}

	public void setUrl(String url) {
		this.url = url;
	}

	public String getHttpVersion() {
		return httpVersion;
	}

	public void setHttpVersion(String httpVersion) {
		this.httpVersion = httpVersion;
	}

	public String getBody() {
		return body;
	}

	public void setBody(String body) {
		this.body = body;
	}

	public void addHeader(String header, String value) {
		headers.put(header, value);
	}

	public String getHeader(String header) {
		return headers.get(header);
	}

	public void setFormVariable(String name, String value) {
		formVariables.put(name, value);
	}

	public String getFormVariable(String name) {
		return formVariables.get(name);
	}
}
