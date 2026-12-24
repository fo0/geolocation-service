package me.fo0.geolocation.service.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Runs against the real server: MockMvc does not parse query strings, and HTTP clients refuse to send
 * the malformed ones.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class GeoApiQueryStringTest {

  @LocalServerPort
  private int port;

  @ParameterizedTest
  @CsvSource({
      "ip=fe80::1%eth0, N/A",
      "ip=8.8.8.8%, N/A",
      "ip=%zz, N/A",
      "ip=%FF, N/A",
      "ip=8.8.8.8&x=%zz, US",
      "x=%&ip=8.8.8.8, US",
      "ip=8.8.8.8&x=%FF, US",
      "=1&ip=8.8.8.8, US",
      "x=%zz&ip=%38.8.8.8, US",
      "x=%zz&ip=8.8.8.8&ip=1.1.1.1, N/A"
  })
  void answersMalformedQueryStringsWith200(String query, String expected) throws Exception {
    assertAnswer(query, expected);
  }

  @Test
  void answersManyParametersWith200() throws Exception {
    assertAnswer("a&".repeat(1100) + "ip=8.8.8.8", "US");
  }

  private void assertAnswer(String query, String expected) throws IOException {
    final String response = get("/?" + query);
    assertThat(response).startsWith("HTTP/1.1 200 ").endsWith("\r\n\r\n" + expected);
    assertThat(response).containsIgnoringCase("\r\nContent-Type: text/plain;charset=UTF-8\r\n");
  }

  private String get(String target) throws IOException {
    try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), port)) {
      socket.getOutputStream().write(
          ("GET " + target + " HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n")
              .getBytes(StandardCharsets.ISO_8859_1));
      return new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }
  }
}
