package ch.heigvd.dai.client;

import ch.heigvd.dai.protocol.ErrorCode;
import ch.heigvd.dai.protocol.Protocol;
import java.util.Arrays;
import java.util.Locale;

/**
 * What the client shows to the user, without any network code: it turns what the user types into
 * a protocol message, and a reply of the server into a readable text.
 */
public final class Display {

  public static final String BANNER =
      """
       ____ _
      / ___(_)_ __   ___ _ __ ___   __ _
     | |   | | '_ \\ / _ \\ '_ ` _ \\ / _` |
     | |___| | | | |  __/ | | | | | (_| |
      \\____|_|_| |_|\\___|_| |_| |_|\\__,_|   seat booking
      """;

  public static final String HELP =
      """
      Commands (not case-sensitive):
        HELLO <name>    identify yourself (1 to 16 letters, digits, - or _)
        SEATS           show the hall
        BOOK <seat>     book a seat, for example: BOOK C4
        CANCEL <seat>   cancel one of your bookings
        MINE            list your seats
        HELP            show this help
        QUIT            leave the application
      """;

  private Display() {}

  /**
   * Turns what the user typed into a protocol message: extra spaces are removed and the command is
   * written in uppercase. "  book   c4 " becomes "BOOK c4".
   */
  public static String toMessage(String input) {
    String[] words = input.trim().split("\\s+");
    words[0] = words[0].toUpperCase(Locale.ROOT);
    return String.join(" ", words);
  }

  /** Turns the reply of the server to a message into a text for the user. */
  public static String render(String message, String reply) {
    String[] sent = message.split(" ");
    String command = sent[0];
    String argument = sent.length > 1 ? sent[1] : "";
    String[] parts = reply.split(" ");

    return switch (parts[0]) {
      case Protocol.OK ->
          switch (command) {
            case Protocol.HELLO -> "Welcome, " + argument + "! Type SEATS to see the hall.";
            case Protocol.BOOK -> "Seat " + argument.toUpperCase(Locale.ROOT) + " is booked for you.";
            case Protocol.CANCEL ->
                "Your booking of seat " + argument.toUpperCase(Locale.ROOT) + " is cancelled.";
            default -> "OK";
          };
      case Protocol.BYE -> "Bye!";
      case Protocol.MINE ->
          parts.length == 1
              ? "You have no seats yet."
              : "Your seats: " + String.join(", ", Arrays.copyOfRange(parts, 1, parts.length));
      case Protocol.SEATS -> renderHall(parts, reply);
      case Protocol.ERROR -> renderError(command, parts, reply);
      default -> unexpected(reply);
    };
  }

  private static String renderHall(String[] parts, String reply) {
    int rows;
    int cols;
    try {
      rows = Integer.parseInt(parts[1]);
      cols = Integer.parseInt(parts[2]);
    } catch (ArrayIndexOutOfBoundsException | NumberFormatException e) {
      return unexpected(reply);
    }
    if (rows < 1 || cols < 1 || parts.length != 3 + rows) {
      return unexpected(reply);
    }

    StringBuilder text = new StringBuilder();
    text.append("     ").append(center("SCREEN", cols * 3)).append('\n');
    text.append("      ").append("=".repeat(cols * 3 - 1)).append('\n');
    text.append("     ");
    for (int col = 1; col <= cols; col++) {
      text.append(String.format("%3d", col));
    }
    text.append('\n');
    for (int row = 0; row < rows; row++) {
      String line = parts[3 + row];
      if (line.length() != cols) {
        return unexpected(reply);
      }
      text.append("  ").append((char) ('A' + row)).append("  ");
      for (char seat : line.toCharArray()) {
        text.append("  ").append(seat);
      }
      text.append('\n');
    }
    text.append("Legend: ")
        .append(Protocol.FREE)
        .append(" free   ")
        .append(Protocol.TAKEN)
        .append(" booked   ")
        .append(Protocol.YOURS)
        .append(" yours");
    return text.toString();
  }

  private static String renderError(String command, String[] parts, String reply) {
    ErrorCode error;
    try {
      error = ErrorCode.fromCode(Integer.parseInt(parts[1]));
    } catch (ArrayIndexOutOfBoundsException | NumberFormatException e) {
      return unexpected(reply);
    }
    if (error == null) {
      return "The server answered with an unknown error: " + reply;
    }
    String text =
        switch (error) {
          case UNKNOWN_MESSAGE ->
              "unknown command or wrong number of parameters. Type HELP to see the commands.";
          case WRONG_TIME ->
              command.equals(Protocol.HELLO)
                  ? "you are already identified."
                  : "identify yourself first with HELLO <name>.";
          case INVALID_NAME ->
              "invalid name. Use 1 to 16 letters, digits, '-' or '_', without spaces.";
          case NAME_IN_USE ->
              "this name is already used by another connected client. Choose another one.";
          case INVALID_SEAT ->
              "this seat does not exist. Write a row letter and a seat number, for example C4"
                  + " (type SEATS to see the hall).";
          case SEAT_TAKEN -> "this seat is already booked. Type SEATS to see the free seats (.).";
          case NOT_YOUR_SEAT ->
              "you cannot cancel this seat: it is not booked by you. Type MINE to see your seats.";
          case LIMIT_REACHED ->
              "you have reached the maximum number of seats per person. Cancel one first.";
        };
    return "Error " + error.code() + ": " + text;
  }

  private static String unexpected(String reply) {
    return "Unexpected answer from the server: " + reply;
  }

  private static String center(String text, int width) {
    int padding = Math.max(0, (width - text.length()) / 2);
    return " ".repeat(padding) + text;
  }
}
