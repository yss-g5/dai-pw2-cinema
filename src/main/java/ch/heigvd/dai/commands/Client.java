package ch.heigvd.dai.commands;

import ch.heigvd.dai.client.Display;
import ch.heigvd.dai.protocol.Protocol;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ConnectException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Callable;
import picocli.CommandLine;

@CommandLine.Command(name = "client", description = "Start a client to book seats on a server.")
public class Client implements Callable<Integer> {

  /** Time the client waits for a reply before giving up. */
  private static final int TIMEOUT_MS = 10_000;

  @CommandLine.Option(
      names = {"-H", "--host"},
      description = "Host of the server (default: ${DEFAULT-VALUE}).",
      defaultValue = "localhost")
  protected String host;

  @CommandLine.Option(
      names = {"-p", "--port"},
      description = "Port of the server (default: ${DEFAULT-VALUE}).",
      defaultValue = "" + Protocol.DEFAULT_PORT)
  protected int port;

  @Override
  public Integer call() {
    // try-with-resources: the socket and the streams are closed whatever happens
    try (Socket socket = new Socket(host, port);
        BufferedReader in =
            new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        BufferedWriter out =
            new BufferedWriter(
                new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        BufferedReader keyboard =
            new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {

      socket.setSoTimeout(TIMEOUT_MS);
      System.out.println(Display.BANNER);
      System.out.printf("Connected to the server %s on port %d.%n%n", host, port);
      System.out.println(Display.HELP);

      // REPL: read a command, send it, print the reply, loop
      while (true) {
        System.out.print("> ");
        System.out.flush();
        String input = keyboard.readLine();
        if (input == null) {
          input = Protocol.QUIT; // end of input (Ctrl+D): leave properly
        }
        if (input.isBlank()) {
          continue;
        }
        if (input.trim().equalsIgnoreCase("HELP")) {
          System.out.println(Display.HELP);
          continue;
        }

        String message = Display.toMessage(input);
        out.write(message + Protocol.END_OF_MESSAGE);
        out.flush();

        String reply = in.readLine();
        if (reply == null) {
          System.err.println(
              "The server closed the connection. Restart the client to connect again.");
          return 1;
        }
        System.out.println(Display.render(message, reply));

        if (reply.equals(Protocol.BYE)) {
          return 0;
        }
      }
    } catch (UnknownHostException e) {
      System.err.printf("Unknown host '%s'. Check the --host option.%n", host);
      return 1;
    } catch (ConnectException e) {
      System.err.printf(
          "Cannot connect to %s on port %d. Is the server running? Check --host and --port.%n",
          host, port);
      return 1;
    } catch (SocketTimeoutException e) {
      System.err.printf(
          "The server did not answer within %d seconds. The connection is closed.%n",
          TIMEOUT_MS / 1000);
      return 1;
    } catch (IllegalArgumentException e) {
      System.err.printf("Invalid port %d: choose a port between 1 and 65535.%n", port);
      return 2;
    } catch (IOException e) {
      System.err.println("Network error: " + e.getMessage() + ". The connection is closed.");
      return 1;
    }
  }
}
