package ch.heigvd.dai.protocol;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A seat of the hall, written as a row letter followed by a seat number, for example "C4". Rows and
 * columns are stored from 0: "C4" is row 2, column 3.
 */
public record Seat(int row, int col) implements Comparable<Seat> {

  private static final Pattern FORMAT = Pattern.compile("([A-Za-z])([0-9]{1,2})");

  /** Reads a seat such as "C4" or "c4". Returns an empty Optional if the text is not a seat. */
  public static Optional<Seat> parse(String text) {
    Matcher matcher = FORMAT.matcher(text);
    if (!matcher.matches()) {
      return Optional.empty();
    }
    int row = Character.toUpperCase(matcher.group(1).charAt(0)) - 'A';
    int col = Integer.parseInt(matcher.group(2)) - 1;
    if (col < 0) {
      return Optional.empty();
    }
    return Optional.of(new Seat(row, col));
  }

  @Override
  public String toString() {
    return "" + (char) ('A' + row) + (col + 1);
  }

  @Override
  public int compareTo(Seat other) {
    if (row != other.row) {
      return Integer.compare(row, other.row);
    }
    return Integer.compare(col, other.col);
  }
}
