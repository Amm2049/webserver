# 01. How a web server works

Lesson: creating a small web server using TDD, design patterns, clean code and refactoring (part 1).
Code: `HttpServer.java` and `HandlerThread.java`.

## The main idea

A web server is a program that waits for a text message, reads it, and sends a text message back.

- The message from the browser is the **request**.
- The message from the server is the **response**.
- **HTTP** is the agreed format for both messages.

Think of a restaurant. `HttpServer` is the door. Each guest gets their own waiter, a `HandlerThread`. The guest orders (request) and the waiter brings the food (response).

## Key words

| Word | Meaning |
|---|---|
| Port | A number that tells the computer which program a connection is for. Ours is 8000. |
| `localhost` | Your own computer. |
| `ServerSocket` | Waits on a port for new connections. There is one for the whole server. |
| `Socket` | The two-way connection to one client. There is a new one for each connection. |
| Client | The program that connects to the server, such as a browser. |
| Thread | A line of work that can run at the same time as others. |

If the computer is a building, the port is a door number and the `ServerSocket` is the person waiting at that door. Normally only one program can listen on a port, so starting the server twice gives an "Address already in use" error.

**Which classes are ours?** `HttpServer` and `HandlerThread` are written in the lesson. `ServerSocket`, `Socket`, `Thread` and `CompletableFuture` are built into Java, and our classes use them.

## What happens when you open `http://localhost:8000/home`

1. The server is waiting at `accept()` on port 8000.
2. The browser connects, and `accept()` returns a `Socket` for it.
3. A new `HandlerThread` takes that socket, and the server goes back to waiting.
4. The browser sends a request through the socket.
5. The `HandlerThread` reads the first line and sends a response.
6. The browser reads the response and draws the page.

## What the messages look like

**Request**

```
GET /home HTTP/1.1
Host: localhost:8000

```

- First line: the method (`GET`), the path (`/home`) and the HTTP version.
- Then the headers, which are extra information, one per line.
- Then an empty line, which ends the headers.
- A `POST` request usually has a body after the empty line, such as form data.

`GET` usually means "give me something". `POST` usually means "here is some data".

**Response** (shortened)

```
HTTP/1.1 200 OK
Content-Type: text/html
Content-Length: 43

<html><h1>Hello from web server</h1></html>
```

- First line: the HTTP version and the status. `200 OK` means it worked.
- `Content-Type` says what kind of content the body is.
- `Content-Length` says how long the body is, in bytes.
- An empty line separates the headers from the body.

In HTTP, each line of the first line and headers ends with `\r\n`.

## The code, in the order it runs

The snippets are shortened. The full code is in the two Java files.

### 1. Open the door (`HttpServer` constructor)

```java
this.serverSocket = new ServerSocket(this.port);
```

This claims port 8000. A `ServerSocket` only listens for connections. It doesn't exchange messages itself.

### 2. Start in the background (`main`)

```java
CompletableFuture.runAsync(() -> {
    webServer.start();
});
```

`start()` keeps looping until the server is stopped. Without `runAsync`, `main` would be stuck there and never reach its timer or `shutdown()`.

### 3. Wait for clients (`start`)

```java
while (this.running) {
    Socket socket = this.serverSocket.accept();
    HandlerThread handler = new HandlerThread(socket);
    handler.start();
}
```

`accept()` pauses until someone connects. Then a new thread takes that client, and the loop goes straight back to waiting. Without `HandlerThread`, a second client would have to wait for a slow first client.

`handler.start()` creates the new thread, which then runs `run()`. Calling `run()` directly would not create one.

### 4. Read the request (`HandlerThread.run`)

```java
DataInputStream din = new DataInputStream(socket.getInputStream());
DataOutputStream dout = new DataOutputStream(socket.getOutputStream());
String message = din.readLine();
```

`din` listens to the client and `dout` talks back. `message` holds only the first line, such as `GET /home HTTP/1.1`.

### 5. Build and send the response (`HandlerThread.run`)

```java
String body = "<html><h1>Hello from web server</h1></html>";
// httpResponse = status line + headers + empty line + body
dout.writeBytes(httpResponse);
dout.flush();
```

`flush()` pushes out anything still waiting to be sent.

The code never looks at the method or path to choose an answer, so `GET /home` and `POST /login` get the same page.

### 6. Close the door (`main`, then `shutdown`)

```java
Thread.sleep(10000);
webServer.shutdown();
```

`Thread.sleep` counts in milliseconds, so this waits 10 seconds, although the printed message says 5. Then `shutdown()` sets `running` to false and closes the `ServerSocket`. That makes the waiting `accept()` throw an exception, so you may see an error in the console at the end.

## The three kinds of thread

| Thread | Its work |
|---|---|
| `main` | Starts everything, waits 10 seconds, then shuts the server down |
| One background thread | Runs `start()` and accepts clients |
| One `HandlerThread` per connection | Reads one request and sends one response |

## Try it

Run `HttpServer`, then open `http://localhost:8000/home` within 10 seconds. The console should include lines like these (the client number changes each time):

```
Server started in port 8000
Client connected 39452
from client GET /home HTTP/1.1
```

A browser may also ask for `/favicon.ico`, the small icon on the tab, so an extra request is normal.

## From working code to a design

`HandlerThread.run()` works, but it mixes different **levels of abstraction**: network code, request code and response code are all in one method. The next step is to split it into classes.

This section is the plan. Only `HttpServer` and `HandlerThread` exist in the code so far.

### 1. What are the responsibilities of this system?

1. Accept connections
2. Manage one client's connection
3. Turn raw text into a request we can use
4. Decide what to do with that request (missing from the code now)
5. Describe the result (status, headers, body)
6. Send that result as HTTP text

### 2 and 3. What things are involved, and which responsibility belongs to which?

| Class | Its one job | Why it's separate |
|---|---|---|
| `HttpServer` | Accept connections | It shouldn't care what clients ask for |
| `HandlerThread` | Manage one client | A slow client shouldn't block the others |
| `HttpRequestParser` | Turn text into a request | Only this changes if the text format changes |
| `HttpRequest` | Hold the method, path, headers and body | Data only, so other classes never cut up strings |
| `Handler` | Decide what to do | This is the app's own logic |
| `HttpResponse` | Hold the status, headers and body | Data only, so handlers don't write HTTP text |
| `ResponseWriter` | Send the response as text | Only this knows the output format |

**Why `GetHandler` and `PostHandler`?** The flow is always the same: take a request, return a response. Only the middle part differs. So `Handler` is the parent class, and each subclass fills in its own part. To support `DELETE`, we would add a `DeleteHandler` and leave the other handlers alone.

### 4. How do these things communicate?

```
HttpServer
  → HandlerThread
      → HttpRequestParser → HttpRequest
      → GetHandler or PostHandler → HttpResponse
      → ResponseWriter → browser
```

`HandlerThread` becomes a coordinator with three steps: parse, handle, write. After parsing, the steps pass objects to each other, not raw text.

### Compared with the teacher's diagram

The classes are the same (`WebServer` in the diagram is our `HttpServer`). One link is different: the diagram connects the parser to `Handler`, while here `HandlerThread` calls the parser. That way, handlers never see raw text and are easier to test. The next lesson may do it the teacher's way.

### The rule to remember

Split code that changes for different reasons, and keep data apart from the code that works on it.
