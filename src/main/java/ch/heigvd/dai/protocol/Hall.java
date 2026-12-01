package ch.heigvd.dai.protocol;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * The cinema hall: its seats, who booked them, and who is connected.
 *
 * <p>One Hall is shared by all the client threads of the server, so every structure here is safe
 * under concurrent accesses. The important operations are atomic: two clients that book the same
 * seat at the same time cannot both succeed.
 */
public final class Hall {

  public static final int MAX_ROWS = 26; // rows A to Z
  public static final int MAX_COLS = 30;

  /** Result of a booking or a cancellation. */
  public enum Result {
    OK,
    INVALID_SEAT,
    TAKEN,
    NOT_YOURS,
    LIMIT_REACHED
  }

  private final int rows;
  private final int cols;
  private final int maxSeatsPerPerson;

  /** Seat -> name of the person who booked it. A free seat is not in the map. */
  private final ConcurrentMap<Seat, String> bookings = new ConcurrentHashMap<>();

  /** Names of the connected clients. A name can only be connected once at a time. */
  private final Set<String> connectedNames = ConcurrentHashMap.newKeySet();

  public Hall(int rows, int cols, int maxSeatsPerPerson) {
    if (rows < 1 || rows > MAX_ROWS) {
      throw new IllegalArgumentException("The number of rows must be between 1 and " + MAX_ROWS);
    }
    if (cols < 1 || cols > MAX_COLS) {
      throw new IllegalArgumentException("The number of seats per row must be between 1 and " + MAX_COLS);
    }
    if (maxSeatsPerPerson < 1) {
      throw new IllegalArgumentException("The maximum number of seats per person must be at least 1");
    }
    this.rows = rows;
    this.cols = cols;
    this.maxSeatsPerPerson = maxSeatsPerPerson;
  }

  public int rows() {
    return rows;
  }

  public int cols() {
    return cols;
  }

  public int maxSeatsPerPerson() {
    return maxSeatsPerPerson;
  }

  /** Reserves a name for a new client. Atomic: returns false if the name is already connected. */
  public boolean connect(String name) {
    return connectedNames.add(name);
  }

  /** Frees the name of a client that leaves. Its bookings are kept. */
  public void disconnect(String name) {
    connectedNames.remove(name);
  }

  public boolean exists(Seat seat) {
    return seat.row() >= 0 && seat.row() < rows && seat.col() >= 0 && seat.col() < cols;
  }

  /** Books a seat for a name. */
  public Result book(Seat seat, String name) {
    if (!exists(seat)) {
      return Result.INVALID_SEAT;
    }
    if (bookings.containsKey(seat)) {
      return Result.TAKEN;
    }
    // A name is connected only once (see connect), so the bookings of a name come from a single
    // thread: its number of seats cannot change between this check and the booking below.
    if (seatsOf(name).size() >= maxSeatsPerPerson) {
      return Result.LIMIT_REACHED;
    }
    // putIfAbsent is atomic: if several clients book this seat at the same time, only the first
    // one gets null (seat was free). The others see the name of the winner.
    return bookings.putIfAbsent(seat, name) == null ? Result.OK : Result.TAKEN;
  }

  /** Cancels a booking, only if it belongs to this name. */
  public Result cancel(Seat seat, String name) {
    if (!exists(seat)) {
      return Result.INVALID_SEAT;
    }
    // remove(key, value) is atomic: it removes the booking only if the seat belongs to this name.
    return bookings.remove(seat, name) ? Result.OK : Result.NOT_YOURS;
  }

  /** The seats booked by a name, sorted (A1, A2, ..., B1, ...). */
  public List<Seat> seatsOf(String name) {
    return bookings.entrySet().stream()
        .filter(entry -> entry.getValue().equals(name))
        .map(Map.Entry::getKey)
        .sorted()
        .toList();
  }

  /**
   * The map of the hall as seen by a name: one word per row, one character per seat ('.' free, 'X'
   * booked by someone else, 'M' booked by this name). Rows are separated by a space.
   */
  public String map(String name) {
    StringJoiner joiner = new StringJoiner(" ");
    for (int row = 0; row < rows; row++) {
      StringBuilder line = new StringBuilder();
      for (int col = 0; col < cols; col++) {
        String owner = bookings.get(new Seat(row, col));
        if (owner == null) {
          line.append(Protocol.FREE);
        } else if (owner.equals(name)) {
          line.append(Protocol.YOURS);
        } else {
          line.append(Protocol.TAKEN);
        }
      }
      joiner.add(line);
    }
    return joiner.toString();
  }
}
