package ch.heigvd.dai.protocol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests of the protocol logic: no server, no client, no socket. */
class SessionTest {

  private Hall hall;

  @BeforeEach
  void setUp() {
    hall = new Hall(3, 4, 2); // rows A to C, seats 1 to 4, at most 2 seats per person
  }

  private Session identified(String name) {
    Session session = new Session(hall);
    assertEquals("OK", session.handle("HELLO " + name));
    return session;
  }

  // Unknown and malformed messages

  @Test
  void answersAnUnknownMessageWithAnError() {
    assertEquals("ERROR 1", new Session(hall).handle("HELLLO alice"));
  }

  @Test
  void answersAnEmptyMessageWithAnError() {
    assertEquals("ERROR 1", new Session(hall).handle(""));
    assertEquals("ERROR 1", new Session(hall).handle("   "));
  }

  @Test
  void commandsAreCaseSensitive() {
    assertEquals("ERROR 1", new Session(hall).handle("hello alice"));
  }

  @Test
  void refusesAWrongNumberOfParameters() {
    Session alice = identified("alice");
    assertEquals("ERROR 1", alice.handle("BOOK"));
    assertEquals("ERROR 1", alice.handle("BOOK A1 A2"));
    assertEquals("ERROR 1", alice.handle("SEATS now"));
    assertEquals("ERROR 1", new Session(hall).handle("HELLO alice smith"));
  }

  // Messages sent at the wrong time

  @Test
  void refusesSeatsBeforeHello() {
    assertEquals("ERROR 2", new Session(hall).handle("SEATS"));
  }

  @Test
  void refusesBookCancelAndMineBeforeHello() {
    Session session = new Session(hall);
    assertEquals("ERROR 2", session.handle("BOOK A1"));
    assertEquals("ERROR 2", session.handle("CANCEL A1"));
    assertEquals("ERROR 2", session.handle("MINE"));
  }

  @Test
  void refusesASecondHello() {
    Session alice = identified("alice");
    assertEquals("ERROR 2", alice.handle("HELLO bob"));
  }

  // HELLO

  @Test
  void refusesAnInvalidName() {
    Session session = new Session(hall);
    assertEquals("ERROR 3", session.handle("HELLO al!ce"));
    assertEquals("ERROR 3", session.handle("HELLO " + "a".repeat(17)));
    assertEquals("OK", session.handle("HELLO " + "a".repeat(16)));
  }

  @Test
  void refusesANameAlreadyConnectedUntilItLeaves() {
    Session alice = identified("alice");
    Session other = new Session(hall);
    assertEquals("ERROR 4", other.handle("HELLO alice"));

    assertEquals("BYE", alice.handle("QUIT"));
    assertEquals("OK", other.handle("HELLO alice"));
  }

  @Test
  void freesTheNameWhenTheConnectionIsLost() {
    Session alice = identified("alice");
    alice.close(); // what the server does when the client disappears without QUIT
    assertEquals("OK", new Session(hall).handle("HELLO alice"));
  }

  // SEATS

  @Test
  void showsAnEmptyHall() {
    assertEquals("SEATS 3 4 .... .... ....", identified("alice").handle("SEATS"));
  }

  @Test
  void showsOwnSeatsAndOtherSeatsDifferently() {
    Session alice = identified("alice");
    Session bob = identified("bob");
    assertEquals("OK", alice.handle("BOOK A1"));
    assertEquals("OK", bob.handle("BOOK C4"));

    assertEquals("SEATS 3 4 M... .... ...X", alice.handle("SEATS"));
    assertEquals("SEATS 3 4 X... .... ...M", bob.handle("SEATS"));
  }

  // BOOK

  @Test
  void booksASeatWrittenInLowercase() {
    Session alice = identified("alice");
    assertEquals("OK", alice.handle("BOOK b2"));
    assertEquals("MINE B2", alice.handle("MINE"));
  }

  @Test
  void refusesASeatAlreadyBooked() {
    Session alice = identified("alice");
    Session bob = identified("bob");
    assertEquals("OK", alice.handle("BOOK B2"));
    assertEquals("ERROR 6", bob.handle("BOOK B2"));
    assertEquals("ERROR 6", alice.handle("BOOK B2"));
  }

  @Test
  void refusesASeatThatDoesNotExist() {
    Session alice = identified("alice");
    assertEquals("ERROR 5", alice.handle("BOOK D1")); // row D does not exist
    assertEquals("ERROR 5", alice.handle("BOOK A5")); // seat 5 does not exist
    assertEquals("ERROR 5", alice.handle("BOOK A0"));
    assertEquals("ERROR 5", alice.handle("BOOK 4A"));
    assertEquals("ERROR 5", alice.handle("BOOK seat"));
  }

  @Test
  void limitsTheNumberOfSeatsPerPerson() {
    Session alice = identified("alice");
    assertEquals("OK", alice.handle("BOOK A1"));
    assertEquals("OK", alice.handle("BOOK A2"));
    assertEquals("ERROR 8", alice.handle("BOOK A3"));
  }

  // CANCEL

  @Test
  void cancelsOnlyOwnSeats() {
    Session alice = identified("alice");
    Session bob = identified("bob");
    assertEquals("OK", alice.handle("BOOK A1"));

    assertEquals("ERROR 7", bob.handle("CANCEL A1")); // booked by alice
    assertEquals("ERROR 7", bob.handle("CANCEL A2")); // free
    assertEquals("ERROR 5", bob.handle("CANCEL Z9")); // does not exist

    assertEquals("OK", alice.handle("CANCEL A1"));
    assertEquals("OK", bob.handle("BOOK A1"));
  }

  // MINE

  @Test
  void listsOwnSeatsInOrder() {
    Session alice = identified("alice");
    assertEquals("MINE", alice.handle("MINE"));
    assertEquals("OK", alice.handle("BOOK C1"));
    assertEquals("OK", alice.handle("BOOK A2"));
    assertEquals("MINE A2 C1", alice.handle("MINE"));
  }

  @Test
  void keepsBookingsAfterTheClientLeaves() {
    Session alice = identified("alice");
    assertEquals("OK", alice.handle("BOOK B3"));
    assertEquals("BYE", alice.handle("QUIT"));

    assertEquals("MINE B3", identified("alice").handle("MINE"));
  }

  // QUIT

  @Test
  void quitSaysByeAndClosesTheSession() {
    Session session = new Session(hall);
    assertEquals("BYE", session.handle("QUIT"));
    assertTrue(session.isClosed());
  }
}
