package ch.heigvd.dai.protocol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

/** Tests of the shared hall, including concurrent accesses. */
class HallTest {

  @RepeatedTest(20)
  void onlyOneOfManyClientsBooksTheSameSeatAtTheSameTime() {
    Hall hall = new Hall(5, 8, 4);
    Seat seat = new Seat(2, 3); // C4
    int clients = 200;
    CountDownLatch start = new CountDownLatch(1);
    AtomicInteger winners = new AtomicInteger();

    try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
      for (int i = 0; i < clients; i++) {
        String name = "client" + i;
        executor.submit(
            () -> {
              start.await(); // all the threads start together
              if (hall.book(seat, name) == Hall.Result.OK) {
                winners.incrementAndGet();
              }
              return null;
            });
      }
      start.countDown();
    } // close() waits for all the tasks

    assertEquals(1, winners.get());
  }

  @Test
  void manyClientsBookDifferentSeatsAtTheSameTime() {
    Hall hall = new Hall(5, 8, 1);
    CountDownLatch start = new CountDownLatch(1);

    try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
      for (int row = 0; row < 5; row++) {
        for (int col = 0; col < 8; col++) {
          Seat seat = new Seat(row, col);
          String name = "client" + seat;
          executor.submit(
              () -> {
                start.await();
                assertEquals(Hall.Result.OK, hall.book(seat, name));
                return null;
              });
        }
      }
      start.countDown();
    }

    assertEquals("XXXXXXXX XXXXXXXX XXXXXXXX XXXXXXXX XXXXXXXX", hall.map("nobody"));
  }

  @Test
  void aNameIsConnectedOnlyOnce() {
    Hall hall = new Hall(1, 1, 1);
    assertEquals(true, hall.connect("alice"));
    assertEquals(false, hall.connect("alice"));
    hall.disconnect("alice");
    assertEquals(true, hall.connect("alice"));
  }

  @Test
  void refusesAnInvalidSize() {
    assertThrows(IllegalArgumentException.class, () -> new Hall(0, 8, 4));
    assertThrows(IllegalArgumentException.class, () -> new Hall(27, 8, 4));
    assertThrows(IllegalArgumentException.class, () -> new Hall(5, 31, 4));
    assertThrows(IllegalArgumentException.class, () -> new Hall(5, 8, 0));
  }
}
