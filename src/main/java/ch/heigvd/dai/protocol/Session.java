package ch.heigvd.dai.protocol;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The protocol logic for one connected client, without any network code.
 *
 * <p>The server reads a line from the socket, gives it to {@link #handle(String)} and writes the
 * returned reply. This way the whole protocol can be tested without a server or a client.
 */
public final class Session {

  private final Hall hall;
  private String name; // null until a successful HELLO
  private boolean closed;

  public Session(Hall hall) {
    this.hall = hall;
  }

  /** Handles one message received from the client and returns the reply to send. */
  public String handle(String message) {
    String trimmed = message.trim();
    if (trimmed.isEmpty()) {
      return ErrorCode.UNKNOWN_MESSAGE.reply();
    }
    String[] parts = trimmed.split(" +");
    String command = parts[0];
    String[] params = Arrays.copyOfRange(parts, 1, parts.length);

    return switch (command) {
      case Protocol.HELLO -> hello(params);
      case Protocol.SEATS -> seats(params);
      case Protocol.BOOK -> book(params);
      case Protocol.CANCEL -> cancel(params);
      case Protocol.MINE -> mine(params);
      case Protocol.QUIT -> quit(params);
      default -> ErrorCode.UNKNOWN_MESSAGE.reply();
    };
  }

  /** True once the client has sent QUIT: the server must close the connection. */
  public boolean isClosed() {
    return closed;
  }

  /** Releases the name of the client. Called when the connection ends, for any reason. */
  public void close() {
    if (name != null) {
      hall.disconnect(name);
      name = null;
    }
    closed = true;
  }

  private String hello(String[] params) {
    if (params.length != 1) {
      return ErrorCode.UNKNOWN_MESSAGE.reply();
    }
    if (name != null) {
      return ErrorCode.WRONG_TIME.reply();
    }
    String candidate = params[0];
    if (!Protocol.NAME.matcher(candidate).matches()) {
      return ErrorCode.INVALID_NAME.reply();
    }
    if (!hall.connect(candidate)) {
      return ErrorCode.NAME_IN_USE.reply();
    }
    name = candidate;
    return Protocol.OK;
  }

  private String seats(String[] params) {
    if (params.length != 0) {
      return ErrorCode.UNKNOWN_MESSAGE.reply();
    }
    if (name == null) {
      return ErrorCode.WRONG_TIME.reply();
    }
    return Protocol.SEATS + " " + hall.rows() + " " + hall.cols() + " " + hall.map(name);
  }

  private String book(String[] params) {
    if (params.length != 1) {
      return ErrorCode.UNKNOWN_MESSAGE.reply();
    }
    if (name == null) {
      return ErrorCode.WRONG_TIME.reply();
    }
    Optional<Seat> seat = Seat.parse(params[0]);
    if (seat.isEmpty()) {
      return ErrorCode.INVALID_SEAT.reply();
    }
    return reply(hall.book(seat.get(), name));
  }

  private String cancel(String[] params) {
    if (params.length != 1) {
      return ErrorCode.UNKNOWN_MESSAGE.reply();
    }
    if (name == null) {
      return ErrorCode.WRONG_TIME.reply();
    }
    Optional<Seat> seat = Seat.parse(params[0]);
    if (seat.isEmpty()) {
      return ErrorCode.INVALID_SEAT.reply();
    }
    return reply(hall.cancel(seat.get(), name));
  }

  private String mine(String[] params) {
    if (params.length != 0) {
      return ErrorCode.UNKNOWN_MESSAGE.reply();
    }
    if (name == null) {
      return ErrorCode.WRONG_TIME.reply();
    }
    List<Seat> seats = hall.seatsOf(name);
    StringBuilder reply = new StringBuilder(Protocol.MINE);
    for (Seat seat : seats) {
      reply.append(' ').append(seat);
    }
    return reply.toString();
  }

  private String quit(String[] params) {
    if (params.length != 0) {
      return ErrorCode.UNKNOWN_MESSAGE.reply();
    }
    close();
    return Protocol.BYE;
  }

  private static String reply(Hall.Result result) {
    return switch (result) {
      case OK -> Protocol.OK;
      case INVALID_SEAT -> ErrorCode.INVALID_SEAT.reply();
      case TAKEN -> ErrorCode.SEAT_TAKEN.reply();
      case NOT_YOURS -> ErrorCode.NOT_YOUR_SEAT.reply();
      case LIMIT_REACHED -> ErrorCode.LIMIT_REACHED.reply();
    };
  }
}
