# 02. Building the web server with TDD

Lesson: creating a small web server using TDD, design patterns, clean code and refactoring (part 2).
Code: `WebServer.java`, `HttpRequest.java`, `HttpRequestParser.java` and their tests, in the package `com.turing.advancedse8.tdd.webserver`.

## The main idea

In this lesson we write the web server again from the beginning, but this time the test comes first.

**TDD** (test-driven development) means writing a small test before the code, then writing only enough code to pass it. It is a cycle of three steps:

1. **Red:** write a test and see it fail. A compile error counts as failing.
2. **Green:** write just enough code to pass.
3. **Refactor:** clean up the code while the tests stay green.

Seeing the test fail first matters. It proves that the test can really catch the problem.

## Key words

| Word | Meaning |
|---|---|
| Code smell | A sign that code could be cleaner, such as duplicated code. |
| Refactoring | Making code cleaner without changing what it does. |
| Test fixture | The shared setup that tests need, such as a ready `WebServer` object. |
| Extract Method | A refactoring that moves some lines into their own method with a clear name. |
| Parser | Code that turns raw text into an object we can use. |
| Template Method | A pattern where the parent class fixes the order of the steps, and subclasses fill in the parts that change. |

## Part 1: `WebServer`

Each new test asks for a little more code.

| Test | What it makes us write |
|---|---|
| After `start()`, the server is running | A `running` field and `isRunning()` |
| After `shutdown()`, it is not running | `shutdown()` sets `running` to false |
| After `start()`, a client can connect | A `ServerSocket` on port 8000 |
| After `shutdown()`, a client can't connect | `shutdown()` closes the `ServerSocket` |

The first test needs no network code at all. The `ServerSocket` appears only when a test needs it.

`WebServer` can't answer requests yet. It opens the port, but it doesn't call `accept()` or send anything back.

### The refactor: a test fixture

Every test started with the same `new WebServer()`. That duplicated code is the code smell. Moving it into a fixture is the fix:

```java
@BeforeEach
void setUp() {
    server = new WebServer();
}

@AfterEach
void tearDown() throws IOException {
    server.shutdown();
}
```

- JUnit calls these methods itself. `setUp` runs before every test, and `tearDown` runs after every test, even a failed one.
- Each test gets its own new server, so one test can't affect another.
- `tearDown` frees port 8000. Otherwise the next test could fail with "Address already in use".
- Some tests already call `shutdown()`, so it must be safe to call twice.

In JUnit 4 these are called `@Before` and `@After`. This project uses JUnit 5. Don't mix the two versions, or the setup won't run.

## Part 2: `HttpRequestParser`

The parser reads the request text and fills in an `HttpRequest` object.

```
POST /api HTTP/1.1                                  ← request line
Content-Type: application/x-www-form-urlencoded     ← headers
Content-Length: 7
                                                    ← blank line
a=2&b=3                                             ← body
```

### Testing without a network

```java
new ByteArrayInputStream(request.getBytes())
```

`parse()` accepts any `InputStream`. A real socket gives one, but so does a piece of text in a test. So we can test the parser alone, with no server running.

### The code, in the order it runs

```java
parseRequestLine(request, dIn);
parseHeaders(request, dIn);
parseBody(request, dIn);
```

This is the result of **Extract Method**. `parse()` now reads like a summary, and the details are in the private methods.

**1. Request line.** Split `POST /api HTTP/1.1` by spaces to get the method, the URL and the version. If there aren't exactly three parts, the parser throws an `IllegalArgumentException`.

**2. Headers.** Read one line at a time and split it at `": "` into a name and a value. Stop at the blank line, because it marks the end of the headers.

**3. Body.** `Content-Length` tells us how many bytes to read. If that header is missing, the parser treats the request as having no body.

**4. Form variables.** If the `Content-Type` is `application/x-www-form-urlencoded`, split the body by `&`, then split each part by `=`. So `a=2&b=3` gives `a` = 2 and `b` = 3.

### Other refactoring

- Repeated text, such as `"Content-Length"`, became **constants**. The name is written in one place, so a typing mistake is harder to make.
- In the tests, helper methods create the input stream and check the request line, so each test shows only what is special about it.

### Details worth remembering

| Detail | Why |
|---|---|
| The name is `parseRequestLine`, not `parseStatusLine` | A status line is the first line of a *response*, such as `HTTP/1.1 200 OK` |
| `readFully`, not `read` | On a network the body can arrive in pieces. `read` may stop early, but `readFully` waits for all of it |
| `a=&b=3` gives an empty value for `a` | `"a=".split("=")` has only one item, so reading the second one would crash |
| The invalid request test expects `IllegalArgumentException` | Expecting any `Exception` could pass because of an unrelated bug |

## How the parts will connect

The plan is to build each part with TDD first, then connect them:

```
parse the request → handle it → write the response
```

The order never changes. Only the handling is different for `GET` and `POST`. That is why the teacher called it a **template pattern**:

```java
abstract class Handler {
    void process(InputStream in, OutputStream out) {
        // 1. parse the request
        // 2. call handle(...)
        // 3. write the response
    }
    abstract HttpResponse handle(HttpRequest request);
}
```

`GetHandler` and `PostHandler` would each write their own `handle()`. This is only a sketch. Just the parser exists so far, and the handler comes next.

## Try it

In Eclipse, right-click the project, then choose **Run As > JUnit Test**. There are 14 tests: 4 for `WebServer` and 10 for `HttpRequestParser`. Stop the lesson 1 server first, because both use port 8000.

## The rule to remember

Write a test, see it fail, write just enough code to pass, then clean up.
