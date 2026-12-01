package ch.heigvd.dai.protocol;

/** Error codes of the protocol. The server replies "ERROR &lt;code&gt;". */
public enum ErrorCode {
  /** Unknown message, or wrong number of parameters. */
  UNKNOWN_MESSAGE(1),
  /** Message sent at the wrong time: not identified yet, or HELLO sent twice. */
  WRONG_TIME(2),
  /** The name does not follow the rules. */
  INVALID_NAME(3),
  /** The name is used by another connected client. */
  NAME_IN_USE(4),
  /** The seat is badly written or outside the hall. */
  INVALID_SEAT(5),
  /** The seat is already booked. */
  SEAT_TAKEN(6),
  /** The seat is not booked by this client. */
  NOT_YOUR_SEAT(7),
  /** The client already has the maximum number of seats. */
  LIMIT_REACHED(8);

  private final int code;

  ErrorCode(int code) {
    this.code = code;
  }

  public int code() {
    return code;
  }

  /** The reply sent by the server, for example "ERROR 6". */
  public String reply() {
    return Protocol.ERROR + " " + code;
  }

  /** The error with this code, or null if the code is unknown. */
  public static ErrorCode fromCode(int code) {
    for (ErrorCode error : values()) {
      if (error.code == code) {
        return error;
      }
    }
    return null;
  }
}
