package ch.heigvd.dai.protocol;

import java.util.regex.Pattern;

/** Constants of the Cinema Seat Booking Protocol (see docs/PROTOCOL.md). */
public final class Protocol {

  /** Default TCP port of the server. */
  public static final int DEFAULT_PORT = 4815;

  /** Every message, in both directions, ends with a line feed. */
  public static final String END_OF_MESSAGE = "\n";

  // Messages sent by the client
  public static final String HELLO = "HELLO";
  public static final String SEATS = "SEATS";
  public static final String BOOK = "BOOK";
  public static final String CANCEL = "CANCEL";
  public static final String MINE = "MINE";
  public static final String QUIT = "QUIT";

  // Replies sent by the server (SEATS and MINE are also replies)
  public static final String OK = "OK";
  public static final String BYE = "BYE";
  public static final String ERROR = "ERROR";

  // Characters of the hall map in a SEATS reply
  public static final char FREE = '.';
  public static final char TAKEN = 'X';
  public static final char YOURS = 'M';

  /** A name: 1 to 16 letters, digits, '-' or '_'. */
  public static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,16}");

  private Protocol() {}
}
