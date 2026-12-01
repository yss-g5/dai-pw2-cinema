package ch.heigvd.dai.protocol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class SeatTest {

  @Test
  void readsASeat() {
    assertEquals(Optional.of(new Seat(2, 3)), Seat.parse("C4"));
    assertEquals(Optional.of(new Seat(2, 11)), Seat.parse("c12"));
  }

  @Test
  void writesASeat() {
    assertEquals("C4", new Seat(2, 3).toString());
    assertEquals("A12", new Seat(0, 11).toString());
  }

  @Test
  void refusesWhatIsNotASeat() {
    assertTrue(Seat.parse("").isEmpty());
    assertTrue(Seat.parse("C").isEmpty());
    assertTrue(Seat.parse("4C").isEmpty());
    assertTrue(Seat.parse("CC").isEmpty());
    assertTrue(Seat.parse("C0").isEmpty());
    assertTrue(Seat.parse("C123").isEmpty());
  }
}
