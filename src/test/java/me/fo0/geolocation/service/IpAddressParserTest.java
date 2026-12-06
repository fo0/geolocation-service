package me.fo0.geolocation.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class IpAddressParserTest {

  @Test
  void parsesValidIpv4Literals() {
    InetAddress addr = IpAddressParser.parseLiteral("8.8.8.8");
    assertThat(addr).isInstanceOf(Inet4Address.class);
    assertThat(addr.getHostAddress()).isEqualTo("8.8.8.8");

    assertThat(IpAddressParser.parseLiteral("0.0.0.0").getHostAddress()).isEqualTo("0.0.0.0");
    assertThat(IpAddressParser.parseLiteral("255.255.255.255").getHostAddress()).isEqualTo("255.255.255.255");
  }

  @Test
  void parsesValidIpv6Literals() {
    InetAddress full = IpAddressParser.parseLiteral("2001:4860:4860:0:0:0:0:8888");
    assertThat(full).isInstanceOf(Inet6Address.class);
    assertThat(full.getHostAddress()).isEqualTo("2001:4860:4860:0:0:0:0:8888");

    InetAddress compressed = IpAddressParser.parseLiteral("2001:4860:4860::8888");
    assertThat(compressed).isEqualTo(full);

    InetAddress loopback = IpAddressParser.parseLiteral("::1");
    assertThat(loopback).isInstanceOf(Inet6Address.class);
    assertThat(loopback.isLoopbackAddress()).isTrue();

    InetAddress unspecified = IpAddressParser.parseLiteral("::");
    assertThat(unspecified).isInstanceOf(Inet6Address.class);
    assertThat(unspecified.isAnyLocalAddress()).isTrue();

    InetAddress trailingCompression = IpAddressParser.parseLiteral("2001:db8::");
    assertThat(trailingCompression).isInstanceOf(Inet6Address.class);
    assertThat(trailingCompression.getHostAddress()).isEqualTo("2001:db8:0:0:0:0:0:0");
  }

  @Test
  void parsesIpv4MappedIpv6Literals() {
    InetAddress mapped = IpAddressParser.parseLiteral("::ffff:8.8.8.8");
    assertThat(mapped).isNotNull();
    assertThat(mapped.getHostAddress()).isEqualTo("8.8.8.8");

    InetAddress fullMapped = IpAddressParser.parseLiteral("0:0:0:0:0:ffff:8.8.8.8");
    assertThat(fullMapped).isEqualTo(mapped);
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {
      " ",
      " 8.8.8.8",
      "8.8.8.8 ",
      "abc",
      "localhost",
      "example.com",
      "1.2.3.4, 5.6.7.8",
      "1.2.3",
      "1.2.3.4.5",
      "256.0.0.1",
      "01.2.3.4",
      "127.1",
      "134744072",
      "1.2.3.-1",
      ".1.2.3.4",
      "1.2.3.4.",
      ":",
      ":::",
      ":1",
      "1:",
      "1::2::3",
      "1:2:3:4:5:6:7:8:9",
      "1:2:3:4:5:6:7::8",
      "2001:db8::gggg",
      "2001:db8::12345",
      "8.8.8.8::",
      "::ffff:8.8.8.8:1",
      "::ffff:256.0.0.1",
      "fe80::1%eth0"
  })
  void rejectsInvalidLiteralsAndHostnames(String input) {
    assertThat(IpAddressParser.parseLiteral(input)).isNull();
  }
}
