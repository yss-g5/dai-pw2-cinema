package ch.heigvd.dai.commands;

import ch.heigvd.dai.protocol.Hall;
import ch.heigvd.dai.protocol.Protocol;
import ch.heigvd.dai.protocol.Session;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.BindException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import picocli.CommandLine;

@CommandLine.Command(name = "server", description = "Start the cinema server.")
public class Server implements Callable<Integer> {

  @CommandLine.Option(
      names = {"-p", "--port"},
      description = "Port to listen on (default: ${DEFAULT-VALUE}).",
      defaultValue = "" + Protocol.DEFAULT_PORT)
  protected int port;

  @CommandLine.Option(
      names = {"-r", "--rows"},
      description = "Number of rows of the hall, 1 to 26 (default: ${DEFAULT-VALUE}).",
      defaultValue = "5")
  protected int rows;

  @CommandLine.Option(
      names = {"-c", "--cols"},
      description = "Number of seats per row, 1 to 30 (default: ${DEFAULT-VALUE}).",
      defaultValue = "8")
  protected int cols;

  @CommandLine.Option(
      names = {"-m", "--max-seats"},
      description = "Maximum number of seats per person (default: ${DEFAULT-VALUE}).",
      defaultValue = "4")
  protected int maxSeats;

  @Override
  public Integer call() {
    Hall hall;
    try {
      hall = new Hall(rows, cols, maxSeats);
    } catch (IllegalArgumentException e) {
      System.err.println("Invalid hall: " + e.getMessage() + ".");
      return 2;
    }

    try (ServerSocket serverSocket = new ServerSocket(port);
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
      System.out.printf(
          "Cinema server listening on port %d (hall of %d rows x %d seats, max %d seats per"
              + " person).%n",
          port, rows, cols, maxSeats);

      while (!serverSocket.isClosed()) {
        Socket socket = serverSocket.accept();
        // One virtual thread per client: a slow client never blocks the others.
        executor.submit(new ClientHandler(socket, hall));
      }
    } catch (BindException e) {
      System.err.printf(
          "Cannot listen on port %d: it is already in use. Stop the other program or choose"
              + " another port with --port.%n",
          port);
      return 1;
    } catch (IllegalArgumentException e) {
      System.err.printf("Invalid port %d: choose a port between 1 and 65535.%n", port);
      return 2;
    } catch (IOException e) {
      System.err.println("Server error: " + e.getMessage());
      return 1;
    }
    return 0;
  }

  /** Talks with one client, in its own thread. */
  static class ClientHandler implements Runnable {

    private final Socket socket;
    private final Hall hall;

    ClientHandler(Socket socket, Hall hall) {
      this.socket = socket;
      this.hall = hall;
    }

    @Override
    public void run() {
      String client = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
      Session session = new Session(hall);
      System.out.printf("[%s] connected%n", client);

      // try-with-resources: the socket and the streams are closed whatever happens
      try (socket;
          BufferedReader in =
              new BufferedReader(
                  new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
          BufferedWriter out =
              new BufferedWriter(
                  new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))) {

        String message;
        // readLine() returns null when the client closes the connection
        while (!session.isClosed() && (message = in.readLine()) != null) {
          String reply = session.handle(message);
          System.out.printf("[%s] %s -> %s%n", client, message, reply);
          out.write(reply + Protocol.END_OF_MESSAGE);
          out.flush();
        }
      } catch (IOException e) {
        System.out.printf("[%s] connection lost: %s%n", client, e.getMessage());
      } finally {
        // Frees the name of the client, even if it left without QUIT
        session.close();
        System.out.printf("[%s] disconnected%n", client);
      }
    }
  }
}
