package me.fo0.geolocation.service.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import me.fo0.geolocation.service.GeoLocationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class GeoApiMockMvcTest {

  @Autowired
  private MockMvc mockMvc;

  private Logger serviceLogger;
  private ListAppender<ILoggingEvent> logAppender;

  @BeforeEach
  void setUp() {
    serviceLogger = (Logger) LoggerFactory.getLogger(GeoLocationService.class);
    logAppender = new ListAppender<>();
    logAppender.start();
    serviceLogger.addAppender(logAppender);
  }

  @AfterEach
  void tearDown() {
    serviceLogger.detachAppender(logAppender);
  }

  @Test
  void resolvesPublicIpv4ToIsoCode() throws Exception {
    mockMvc.perform(get("/").param("ip", "8.8.8.8"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
        .andExpect(content().string("US"));
  }

  @Test
  void resolvesPublicIpv6ToIsoCode() throws Exception {
    mockMvc.perform(get("/").param("ip", "2001:4860:4860::8888"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
        .andExpect(content().string("US"));

    mockMvc.perform(get("/").param("ip", "2a02:587:a12:f000:e9bf:9b70:4fd:c66"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
        .andExpect(content().string("GR"));

    mockMvc.perform(get("/").param("ip", "::ffff:8.8.8.8"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
        .andExpect(content().string("US"));
  }

  @ParameterizedTest
  @ValueSource(strings = {
      "10.0.0.1",
      "127.0.0.1",
      "192.168.1.1",
      "255.255.255.255",
      "::1",
      "",
      "abc",
      "localhost",
      "1.2.3.4, 5.6.7.8"
  })
  void returnsNAWith200TextPlainAndNoErrorLogForPrivateUnknownOrInvalidIps(String ip) throws Exception {
    mockMvc.perform(get("/").param("ip", ip))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
        .andExpect(content().string("N/A"));

    assertThat(logAppender.list)
        .noneMatch(event -> event.getLevel().isGreaterOrEqual(Level.WARN));
  }

  @Test
  void returnsNAWhenIpParameterIsOmitted() throws Exception {
    mockMvc.perform(get("/"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
        .andExpect(content().string("N/A"));
  }

  @Test
  void detailsReturnsJsonForKnownIpAnd404Otherwise() throws Exception {
    mockMvc.perform(get("/details").param("ip", "8.8.8.8"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.country.iso_code").value("US"));

    for (String ip : new String[] {"10.0.0.1", "", "abc", "255.255.255.255"}) {
      mockMvc.perform(get("/details").param("ip", ip))
          .andExpect(status().isNotFound());
    }
  }
}
