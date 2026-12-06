package me.fo0.geolocation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.maxmind.geoip2.DatabaseReader;
import com.maxmind.geoip2.model.CountryResponse;
import com.maxmind.geoip2.record.Country;
import java.io.IOException;
import java.net.InetAddress;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

class GeoLocationServiceTest {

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
  void handlesDisabledReaderGracefully() {
    GeoLocationService service = new GeoLocationService(null);
    assertThat(service.countryIsoCode("8.8.8.8")).isEqualTo("N/A");
    assertThat(service.countryResponse("8.8.8.8")).isNull();
  }

  @Test
  void normalizesLowercaseIsoCodeToUppercase() throws Exception {
    DatabaseReader reader = mock(DatabaseReader.class);
    CountryResponse response = mockResponse("de");
    when(reader.tryCountry(any(InetAddress.class))).thenReturn(Optional.of(response));

    GeoLocationService service = new GeoLocationService(reader);
    assertThat(service.countryIsoCode("8.8.8.8")).isEqualTo("DE");
  }

  @Test
  void mapsNoneAndUnknownToNAWithoutErrorLog() throws Exception {
    DatabaseReader reader = mock(DatabaseReader.class);
    CountryResponse noneResponse = mockResponse("None");
    CountryResponse unknownResponse = mockResponse("Unknown");
    when(reader.tryCountry(any(InetAddress.class)))
        .thenReturn(Optional.of(noneResponse))
        .thenReturn(Optional.of(unknownResponse))
        .thenReturn(Optional.empty());

    GeoLocationService service = new GeoLocationService(reader);

    assertThat(service.countryIsoCode("10.0.0.1")).isEqualTo("N/A");
    assertThat(service.countryIsoCode("10.0.0.2")).isEqualTo("N/A");
    assertThat(service.countryIsoCode("255.255.255.255")).isEqualTo("N/A");

    assertThat(logAppender.list)
        .noneMatch(event -> event.getLevel().isGreaterOrEqual(Level.WARN));
  }

  @Test
  void logsIoExceptionAtErrorLevelWithThrowable() throws Exception {
    DatabaseReader reader = mock(DatabaseReader.class);
    when(reader.tryCountry(any(InetAddress.class))).thenThrow(new IOException("corrupt db"));

    GeoLocationService service = new GeoLocationService(reader);

    assertThat(service.countryIsoCode("8.8.8.8")).isEqualTo("N/A");
    assertThat(logAppender.list)
        .anySatisfy(event -> {
          assertThat(event.getLevel()).isEqualTo(Level.ERROR);
          assertThat(event.getThrowableProxy()).isNotNull();
          assertThat(event.getThrowableProxy().getMessage()).isEqualTo("corrupt db");
        });
  }

  private static CountryResponse mockResponse(String isoCode) {
    Country country = mock(Country.class);
    when(country.getIsoCode()).thenReturn(isoCode);
    CountryResponse response = mock(CountryResponse.class);
    when(response.getCountry()).thenReturn(country);
    return response;
  }
}
