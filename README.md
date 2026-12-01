# Cinema seat booking

A small network application to book seats in a cinema hall, written for the
practical work 2 of the DAI course (HEIG-VD, class DAI-TIC-C).

A **server** holds the hall. Several **clients** connect to it at the same time
over TCP, identify themselves, look at the hall and book or cancel seats from a
REPL. If two clients book the same seat at the same time, only one gets it.

```text
> seats
              SCREEN
      =======================
       1  2  3  4  5  6  7  8
  A    .  .  .  .  .  .  .  .
  B    .  .  .  .  .  .  .  .
  C    .  .  .  M  M  X  .  .
  D    .  .  .  .  .  .  .  .
  E    .  .  .  .  .  .  .  .
Legend: . free   X booked   M yours
> book c6
Error 6: this seat is already booked. Type SEATS to see the free seats (.).
```

Author: [yss-g5](https://github.com/yss-g5)

## Table of contents

- [The protocol](#the-protocol)
- [Run the application with Docker](#run-the-application-with-docker)
- [Build and run the application with Java](#build-and-run-the-application-with-java)
- [Usage](#usage)
- [Run the tests](#run-the-tests)
- [Build and publish the Docker image](#build-and-publish-the-docker-image)
- [How it works](#how-it-works)
- [Dependencies](#dependencies)
- [Sources and use of AI](#sources-and-use-of-ai)

## The protocol

The application uses the **Cinema Seat Booking Protocol (CSBP)**, a text
protocol over TCP, on port 4815 by default. Its specification, with the
messages, the error codes and sequence diagrams, is in
[docs/PROTOCOL.md](docs/PROTOCOL.md).

| Client sends    | Server replies                                     |
| --------------- | -------------------------------------------------- |
| `HELLO <name>`  | `OK` or `ERROR 2/3/4`                              |
| `SEATS`         | `SEATS <rows> <cols> <row1> ... <rowN>`            |
| `BOOK <seat>`   | `OK` or `ERROR 5/6/8`                              |
| `CANCEL <seat>` | `OK` or `ERROR 5/7`                                |
| `MINE`          | `MINE <seat1> <seat2> ...`                         |
| `QUIT`          | `BYE`, then the server closes the connection       |
| anything else   | `ERROR 1`                                          |

## Run the application with Docker

You only need [Docker](https://docs.docker.com/get-docker/). The image is
published on GitHub Container Registry:
`ghcr.io/yss-g5/dai-pw2-cinema:latest`.

Create a Docker network, so that the client containers can reach the server
container by its name:

```sh
docker network create dai-cinema
```

Start the server, in a first terminal:

```sh
docker run --rm -it --network dai-cinema --name cinema-server -p 4815:4815 ghcr.io/yss-g5/dai-pw2-cinema:latest server
```

Start a client, in another terminal. Start as many clients as you like, each
in its own terminal:

```sh
docker run --rm -it --network dai-cinema ghcr.io/yss-g5/dai-pw2-cinema:latest client --host cinema-server
```

The server also publishes port 4815 on your machine, so a client started with
Java (see below) can connect to it with `--host localhost`.

Stop the server with `Ctrl+C`. To remove the network afterwards:

```sh
docker network rm dai-cinema
```

## Build and run the application with Java

You need Java 21 or later. Clone the repository and build the application with
the Maven wrapper:

```sh
git clone https://github.com/yss-g5/dai-pw2-cinema.git
cd dai-pw2-cinema
./mvnw clean package
```

On Windows (cmd or PowerShell), use `mvnw.cmd clean package` instead of
`./mvnw clean package`.

Start the server, in a first terminal:

```sh
java -jar target/dai-pw2-cinema-1.0-SNAPSHOT.jar server
```

Start a client, in another terminal:

```sh
java -jar target/dai-pw2-cinema-1.0-SNAPSHOT.jar client
```

## Usage

Without arguments, the application shows its help:

```text
Missing required subcommand
Usage: dai-pw2-cinema-1.0-SNAPSHOT.jar [-hV] [COMMAND]
A cinema seat booking application, over TCP.
  -h, --help      Show this help message and exit.
  -V, --version   Print version information and exit.
Commands:
  server  Start the cinema server.
  client  Start a client to book seats on a server.
```

### Server

```text
Usage: dai-pw2-cinema-1.0-SNAPSHOT.jar server [-hV] [-c=<cols>] [-m=<maxSeats>]
       [-p=<port>] [-r=<rows>]
Start the cinema server.
  -c, --cols=<cols>   Number of seats per row, 1 to 30 (default: 8).
  -h, --help          Show this help message and exit.
  -m, --max-seats=<maxSeats>
                      Maximum number of seats per person (default: 4).
  -p, --port=<port>   Port to listen on (default: 4815).
  -r, --rows=<rows>   Number of rows of the hall, 1 to 26 (default: 5).
  -V, --version       Print version information and exit.
```

For example, a hall of 10 rows of 12 seats, with 2 seats per person at most:

```sh
java -jar target/dai-pw2-cinema-1.0-SNAPSHOT.jar server --rows 10 --cols 12 --max-seats 2
```

The server prints each message it receives and its reply:

```text
Cinema server listening on port 4815 (hall of 5 rows x 8 seats, max 4 seats per person).
[127.0.0.1:63611] connected
[127.0.0.1:63611] HELLO alice -> OK
[127.0.0.1:63611] BOOK C4 -> OK
[127.0.0.1:63612] connected
[127.0.0.1:63612] HELLO bob -> OK
[127.0.0.1:63612] BOOK C4 -> ERROR 6
```

### Client

```text
Usage: dai-pw2-cinema-1.0-SNAPSHOT.jar client [-hV] [-H=<host>] [-p=<port>]
Start a client to book seats on a server.
  -h, --help          Show this help message and exit.
  -H, --host=<host>   Host of the server (default: localhost).
  -p, --port=<port>   Port of the server (default: 4815).
  -V, --version       Print version information and exit.
```

The client is a REPL: type a command, read the answer, and so on until `QUIT`.
Commands are not case-sensitive in the client (it sends them in uppercase):

```text
> hello alice
Welcome, alice! Type SEATS to see the hall.
> book C4
Seat C4 is booked for you.
> book Z9
Error 5: this seat does not exist. Write a row letter and a seat number, for example C4 (type SEATS to see the hall).
> mine
Your seats: C4
> cancel C4
Your booking of seat C4 is cancelled.
> quit
Bye!
```

The client explains network errors too, for example:

```text
Cannot connect to localhost on port 4815. Is the server running? Check --host and --port.
```

## Run the tests

The protocol logic is separated from the network code, so the tests need no
server and no client:

```sh
./mvnw test
```

- [SessionTest](src/test/java/ch/heigvd/dai/protocol/SessionTest.java): every
  message and every error code of the protocol, including unknown messages and
  messages sent at the wrong time.
- [HallTest](src/test/java/ch/heigvd/dai/protocol/HallTest.java): 200 threads
  book the same seat at the same time, exactly one succeeds (repeated 20 times).
- [SeatTest](src/test/java/ch/heigvd/dai/protocol/SeatTest.java) and
  [DisplayTest](src/test/java/ch/heigvd/dai/client/DisplayTest.java): seat
  names and what the client shows.

## Build and publish the Docker image

The [Dockerfile](Dockerfile) builds the application with the Maven wrapper
inside Docker (multi-stage build), so building the image only needs Docker:

```sh
git clone https://github.com/yss-g5/dai-pw2-cinema.git
cd dai-pw2-cinema
docker build -t ghcr.io/yss-g5/dai-pw2-cinema:latest .
```

To publish the image on GitHub Container Registry, log in with your GitHub
username and, as password, a
[personal access token (classic)](https://github.com/settings/tokens) with the
`write:packages` scope, then push the image:

```sh
docker login ghcr.io -u yss-g5
docker push ghcr.io/yss-g5/dai-pw2-cinema:latest
```

The image is public: anyone can pull it without logging in. A GitHub Actions
workflow ([build-and-publish.yml](.github/workflows/build-and-publish.yml))
also runs these steps on each push to `main`, after the tests.

## How it works

```text
src/main/java/ch/heigvd/dai/
├── Main.java                 entry point (picocli)
├── commands/
│   ├── Root.java             the "server" and "client" subcommands
│   ├── Server.java           TCP server: one virtual thread per client
│   └── Client.java           TCP client: the REPL
├── protocol/                 the protocol, without any network code
│   ├── Protocol.java         port, messages, encoding constants
│   ├── ErrorCode.java        the error codes
│   ├── Seat.java             a seat such as "C4"
│   ├── Hall.java             the hall shared by all the clients
│   └── Session.java          handle(message) -> reply, for one client
└── client/
    └── Display.java          what the client shows to the user
```

- **Network code**: the server accepts connections with a `ServerSocket` and
  gives each client to an `ExecutorService` with one virtual thread per task.
  Each client handler reads a line, calls `Session.handle(line)` and writes the
  reply. Sockets and streams are closed by try-with-resources whatever happens,
  and the name of a client is freed when it leaves, even without `QUIT`.
- **Shared data**: the `Hall` is shared by all the client threads. The bookings
  are a `ConcurrentHashMap<Seat, String>`. Booking uses the atomic
  `putIfAbsent`, so two clients cannot both book the same seat; cancelling uses
  the atomic `remove(seat, name)`, so a client can only cancel its own seat.
  The connected names are a concurrent set (`ConcurrentHashMap.newKeySet()`),
  whose atomic `add` makes a name usable by only one client at a time.

## Dependencies

- [picocli](https://picocli.info/): the command line interface (`server` and
  `client` subcommands, options and help).
- [JUnit 5](https://junit.org/junit5/): the tests.

The network communication only uses the Java classes seen in the course
(`java.net` and `java.io`).

## Sources and use of AI

- The project structure (picocli `Main` and `Root`, multi-threaded TCP server
  with concurrent data structures) follows the examples of the
  [HEIG-VD DAI course](https://github.com/heig-vd-dai-course/heig-vd-dai-course).
- The specification follows the structure of the SMS protocol example of the
  course.
- This project was produced with **Claude Code** (Anthropic's AI assistant). It
  was used to choose the idea, write the protocol specification, the Java code,
  the tests, the Dockerfile, the GitHub Actions workflow and this README.
