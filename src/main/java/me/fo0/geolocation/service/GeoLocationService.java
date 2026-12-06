package me.fo0.geolocation.service;

import com.maxmind.geoip2.DatabaseReader;
import com.maxmind.geoip2.exception.GeoIp2Exception;
import com.maxmind.geoip2.model.CountryResponse;
import java.io.IOException;
import java.net.InetAddress;
import java.util.Locale;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class GeoLocationService {

  public static final String EMPTY = "N/A";
  private final DatabaseReader reader;

  public GeoLocationService(@Nullable DatabaseReader reader) {
    this.reader = reader;
  }

  public CountryResponse countryResponse(InetAddress inetAddress) {
    log.trace("resolving ip: {}", inetAddress);
    if (inetAddress == null || reader == null) {
      return null;
    }

    try {
      final CountryResponse response = reader.tryCountry(inetAddress).orElse(null);
      final String isoCode = extractValidIsoCode(response);
      if (isoCode == null) {
        log.debug("ip not found in database: {}", inetAddress);
        return null;
      }
      log.debug("ip resolved {} -> {}", inetAddress, isoCode);
      return response;
    } catch (IOException | GeoIp2Exception e) {
      log.error("error resolving ip: {}", inetAddress, e);
      return null;
    }
  }

  public CountryResponse countryResponse(String ipAddress) {
    final InetAddress inetAddress = IpAddressParser.parseLiteral(ipAddress);
    if (inetAddress == null) {
      log.debug("invalid ip literal: {}", ipAddress);
      return null;
    }
    return countryResponse(inetAddress);
  }

  public String countryIsoCode(String ipAddress) {
    return extractCountryCode(countryResponse(ipAddress));
  }

  public String countryIsoCode(InetAddress inetAddress) {
    return extractCountryCode(countryResponse(inetAddress));
  }

  private static String extractCountryCode(CountryResponse countryResponse) {
    final String isoCode = extractValidIsoCode(countryResponse);
    return isoCode != null ? isoCode : EMPTY;
  }

  private static String extractValidIsoCode(CountryResponse countryResponse) {
    if (countryResponse == null || countryResponse.getCountry() == null) {
      return null;
    }
    final String isoCode = countryResponse.getCountry().getIsoCode();
    if (isoCode == null || isoCode.length() != 2) {
      return null;
    }
    if (!isAsciiLetter(isoCode.charAt(0)) || !isAsciiLetter(isoCode.charAt(1))) {
      return null;
    }
    return isoCode.toUpperCase(Locale.ROOT);
  }

  private static boolean isAsciiLetter(char c) {
    return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
  }
}