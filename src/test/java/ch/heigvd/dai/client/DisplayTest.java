package ch.heigvd.dai.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests of what the client shows, without any server. */
class DisplayTest {

  @Test
  void turnsUserInputIntoAMessage() {
    assertEquals("BOOK c4", Display.toMessage("  book   c4 "));
    assertEquals("SEATS", Display.toMessage("seats"));
  }

  @Test
  void explainsAnError() {
    assertEquals(
        "Error 6: this seat is already booked. Type SEATS to see the free seats (.).",
        Display.render("BOOK C4", "ERROR 6"));
    assertTrue(Display.render("FOO", "ERROR 1").contains("Type HELP"));
    assertTrue(Display.render("SEATS", "ERROR 2").contains("HELLO <name>"));
    assertTrue(Display.render("HELLO bob", "ERROR 2").contains("already identified"));
  }

  @Test
  void showsTheHall() {
    String hall = Display.render("SEATS", "SEATS 2 3 M.. .X.");
    assertTrue(hall.contains("SCREEN"));
    assertTrue(hall.contains("  A    M  .  ."));
    assertTrue(hall.contains("  B    .  X  ."));
  }

  @Test
  void showsOwnSeats() {
    assertEquals("You have no seats yet.", Display.render("MINE", "MINE"));
    assertEquals("Your seats: A2, C1", Display.render("MINE", "MINE A2 C1"));
  }

  @Test
  void confirmsSuccessfulCommands() {
    assertEquals("Seat C4 is booked for you.", Display.render("BOOK c4", "OK"));
    assertEquals("Welcome, alice! Type SEATS to see the hall.", Display.render("HELLO alice", "OK"));
  }

  @Test
  void detectsAnUnexpectedReply() {
    assertTrue(Display.render("SEATS", "SEATS 2 3 M..").startsWith("Unexpected"));
    assertTrue(Display.render("SEATS", "HELLO").startsWith("Unexpected"));
    assertTrue(Display.render("BOOK C4", "ERROR 42").contains("unknown error"));
  }
}
