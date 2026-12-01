# Cinema Seat Booking Protocol (CSBP)

## Section 1 - Overview

The Cinema Seat Booking Protocol (CSBP) lets several clients book seats in the
same cinema hall at the same time.

A server holds the hall: a grid of rows (letters `A`, `B`, `C`, ...) and seats
(numbers `1`, `2`, `3`, ...). A seat is written as its row letter followed by
its number, for example `C4`.

A client connects to the server and identifies itself with a name. It can then
look at the hall, book free seats, cancel its own bookings and list its seats.

The rules of the hall:

- a seat is booked by at most one person: if two clients book the same seat at
  the same time, only one of them gets it;
- a person can book a limited number of seats (4 by default);
- a person can only cancel their own bookings;
- a name can only be used by one connected client at a time;
- the bookings stay on the server when a client leaves: a client that comes
  back with the same name finds its seats again.

The size of the hall (5 rows of 8 seats by default) and the limit of seats per
person are chosen when the server starts. The bookings are kept in memory: they
are lost when the server stops.

## Section 2 - Transport protocol

CSBP uses **TCP**. Booking a seat is a transaction: the client must be sure that
its request arrived and must receive the answer, in the right order. TCP
guarantees this; with UDP, a lost `BOOK` or a lost answer would leave the user
not knowing if the seat is booked. TCP also gives a connection that matches a
client session: the server knows who is connected, and knows when a client
leaves, even without saying goodbye.

- **Port**: the server listens on TCP port **4815** by default.
- **Encoding**: all messages are text encoded in **UTF-8**.
- **End of message**: each message is a single line that ends with a line feed
  (`\n`, LF). A carriage return before the line feed (`\r\n`) is accepted.
- **Format**: a message is a command, optionally followed by parameters,
  separated by one space. Commands are case-sensitive and written in uppercase.
  Seats are not case-sensitive (`c4` is `C4`).

The client opens the connection and always speaks first. Each message sent by
the client receives **exactly one reply** from the server, in the order of the
messages. The server never sends a message on its own.

The connection is closed:

- normally, when the client sends `QUIT`: the server replies `BYE` and closes
  the connection;
- abnormally, when the client or the server closes the connection without
  `QUIT` (program stopped, network error). The server then frees the name of
  the client. In both cases, the bookings are kept.

The client waits 10 seconds at most for a reply. After that, it considers the
server unreachable and closes the connection.

## Section 3 - Messages

A client is first **connected**: it can only send `HELLO` and `QUIT`. After a
successful `HELLO`, it is **identified** and can send all the other messages
except `HELLO`.

| Message          | Connected | Identified |
| ---------------- | --------- | ---------- |
| `HELLO <name>`   | yes       | `ERROR 2`  |
| `SEATS`          | `ERROR 2` | yes        |
| `BOOK <seat>`    | `ERROR 2` | yes        |
| `CANCEL <seat>`  | `ERROR 2` | yes        |
| `MINE`           | `ERROR 2` | yes        |
| `QUIT`           | yes       | yes        |

### Identify yourself

The client chooses the name used for its bookings.

#### Request

```text
HELLO <name>
```

- `name`: 1 to 16 characters among letters (`A-Z`, `a-z`), digits, `-` and
  `_`. Names are case-sensitive (`Alice` and `alice` are two names).

#### Response

- `OK`: the client is identified with this name.
- `ERROR <code>`: an error occurred. The error code is one of:
  - `1`: the number of parameters is wrong (for example, a name with a space).
  - `2`: the client is already identified.
  - `3`: the name does not follow the rules above.
  - `4`: the name is used by another connected client.

### Show the hall

The client asks for the state of every seat.

#### Request

```text
SEATS
```

#### Response

- `SEATS <rows> <cols> <row1> <row2> ... <rowN>`: the hall has `rows` rows of
  `cols` seats. Then comes one word per row, from row `A` to the last one. Each
  word has one character per seat, from seat `1` to seat `cols`:
  - `.`: the seat is free;
  - `X`: the seat is booked by someone else;
  - `M`: the seat is booked by this client (mine).
- `ERROR <code>`: an error occurred. The error code is one of:
  - `1`: the message has parameters.
  - `2`: the client is not identified.

Example: in a hall of 3 rows of 4 seats where this client booked `A1` and
someone else booked `C4`, the reply is `SEATS 3 4 M... .... ...X`.

### Book a seat

The client books a free seat.

#### Request

```text
BOOK <seat>
```

- `seat`: a row letter followed by a seat number, for example `C4`.

#### Response

- `OK`: the seat is booked for this client.
- `ERROR <code>`: an error occurred. The error code is one of:
  - `1`: the number of parameters is wrong.
  - `2`: the client is not identified.
  - `5`: the seat is badly written or is outside the hall.
  - `6`: the seat is already booked, by someone else or by this client.
  - `8`: this client already has the maximum number of seats.

### Cancel a booking

The client cancels one of its bookings. The seat becomes free.

#### Request

```text
CANCEL <seat>
```

- `seat`: a row letter followed by a seat number, for example `C4`.

#### Response

- `OK`: the booking is cancelled.
- `ERROR <code>`: an error occurred. The error code is one of:
  - `1`: the number of parameters is wrong.
  - `2`: the client is not identified.
  - `5`: the seat is badly written or is outside the hall.
  - `7`: the seat is not booked by this client (it is free, or booked by
    someone else).

### List my seats

The client asks for the seats it booked.

#### Request

```text
MINE
```

#### Response

- `MINE <seat1> <seat2> ...`: the seats booked by this client, sorted by row
  then by number. `MINE` alone means that the client has no seats.
- `ERROR <code>`: an error occurred. The error code is one of:
  - `1`: the message has parameters.
  - `2`: the client is not identified.

### Leave

The client ends the session.

#### Request

```text
QUIT
```

#### Response

- `BYE`: the server then closes the connection. The name of the client is
  freed; its bookings are kept.
- `ERROR 1`: the message has parameters.

### Errors

| Code | Meaning                                                        |
| ---- | -------------------------------------------------------------- |
| `1`  | Unknown message, or wrong number of parameters                 |
| `2`  | Message sent at the wrong time (see the table above)           |
| `3`  | Invalid name                                                   |
| `4`  | Name already used by a connected client                        |
| `5`  | Invalid seat: badly written or outside the hall                |
| `6`  | Seat already booked                                            |
| `7`  | Seat not booked by this client                                 |
| `8`  | Maximum number of seats per person reached                     |

- **Unknown message**: any message that is not one of the commands above
  (including an empty line or a command in lowercase) receives `ERROR 1`. The
  connection stays open.
- **Message at the wrong time**: receives `ERROR 2` (see the table at the start
  of this section). The connection stays open.
- When several errors apply, the server checks in this order: unknown command,
  number of parameters, wrong time, then the errors of the message in the order
  of their codes.

## Section 4 - Examples

### Functional example

Alice connects, identifies herself, looks at the hall, books two seats, lists
them and leaves.

```mermaid
sequenceDiagram
    participant C as Client (alice)
    participant S as Server
    C->>S: Open the TCP connection (port 4815)
    C->>S: HELLO alice
    S-->>C: OK
    C->>S: SEATS
    S-->>C: SEATS 5 8 ........ ........ ........ ........ ........
    C->>S: BOOK C4
    S-->>C: OK
    C->>S: BOOK C5
    S-->>C: OK
    C->>S: MINE
    S-->>C: MINE C4 C5
    C->>S: QUIT
    S-->>C: BYE
    S->>C: Close the TCP connection
```

### Two clients book the same seat

Alice and Bob send `BOOK C4` at the same time. The server handles each client
in its own thread, but the booking is atomic: only one of them gets the seat.

```mermaid
sequenceDiagram
    participant A as Client (alice)
    participant S as Server
    participant B as Client (bob)
    A->>S: BOOK C4
    B->>S: BOOK C4
    Note over S: C4 is given to the first booking that reaches the hall
    S-->>A: OK
    S-->>B: ERROR 6
    B->>S: SEATS
    S-->>B: SEATS 5 8 ........ ........ ...X.... ........ ........
    B->>S: BOOK C5
    S-->>B: OK
```

### Error examples

A client sends messages before identifying itself, then an unknown message,
then invalid seats, and cancels a seat that is not its own.

```mermaid
sequenceDiagram
    participant C as Client (bob)
    participant S as Server
    C->>S: Open the TCP connection (port 4815)
    C->>S: BOOK C4
    S-->>C: ERROR 2
    C->>S: HELLO bob!
    S-->>C: ERROR 3
    C->>S: HELLO bob
    S-->>C: OK
    C->>S: RESERVE C4
    S-->>C: ERROR 1
    C->>S: BOOK Z9
    S-->>C: ERROR 5
    C->>S: CANCEL C4
    S-->>C: ERROR 7
    C->>S: QUIT
    S-->>C: BYE
    S->>C: Close the TCP connection
```

### The client leaves without QUIT

The connection is lost (the client program is stopped). The server frees the
name; the bookings are kept, and the client finds them when it comes back.

```mermaid
sequenceDiagram
    participant C as Client (alice)
    participant S as Server
    C->>S: HELLO alice
    S-->>C: OK
    C->>S: BOOK A1
    S-->>C: OK
    C--xS: Connection lost
    Note over S: The name alice is freed, A1 stays booked
    C->>S: Open a new TCP connection
    C->>S: HELLO alice
    S-->>C: OK
    C->>S: MINE
    S-->>C: MINE A1
```
