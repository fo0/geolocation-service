package me.fo0.geolocation.service;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * Parses IPv4 and IPv6 literals strictly without performing DNS lookups.
 */
final class IpAddressParser {

  private IpAddressParser() {
  }

  static InetAddress parseLiteral(String ipAddress) {
    if (ipAddress == null || ipAddress.isEmpty()) {
      return null;
    }

    final byte[] bytes;
    if (ipAddress.indexOf(':') >= 0) {
      bytes = parseIpv6(ipAddress);
    } else if (ipAddress.indexOf('.') >= 0) {
      bytes = parseIpv4(ipAddress);
    } else {
      return null;
    }

    if (bytes == null) {
      return null;
    }

    try {
      return InetAddress.getByAddress(bytes);
    } catch (UnknownHostException e) {
      return null;
    }
  }

  private static byte[] parseIpv4(String ip) {
    final byte[] out = new byte[4];
    int partIndex = 0;
    int partStart = 0;
    final int len = ip.length();

    for (int i = 0; i <= len; i++) {
      if (i == len || ip.charAt(i) == '.') {
        if (partIndex >= 4) {
          return null;
        }
        final int octet = parseDecimalOctet(ip, partStart, i);
        if (octet < 0) {
          return null;
        }
        out[partIndex++] = (byte) octet;
        partStart = i + 1;
      }
    }

    return partIndex == 4 ? out : null;
  }

  private static int parseDecimalOctet(String s, int start, int end) {
    final int digits = end - start;
    if (digits < 1 || digits > 3) {
      return -1;
    }
    if (digits > 1 && s.charAt(start) == '0') {
      return -1;
    }
    int value = 0;
    for (int i = start; i < end; i++) {
      final char c = s.charAt(i);
      if (c < '0' || c > '9') {
        return -1;
      }
      value = value * 10 + (c - '0');
    }
    return value <= 255 ? value : -1;
  }

  private static byte[] parseIpv6(String ip) {
    final int doubleColon = ip.indexOf("::");
    if (doubleColon != -1 && ip.indexOf("::", doubleColon + 2) != -1) {
      return null;
    }

    final int[] leftGroups;
    final int[] rightGroups;

    if (doubleColon != -1) {
      final String leftPart = ip.substring(0, doubleColon);
      final String rightPart = ip.substring(doubleColon + 2);
      leftGroups = leftPart.isEmpty() ? new int[0] : parseIpv6Groups(leftPart, false);
      rightGroups = rightPart.isEmpty() ? new int[0] : parseIpv6Groups(rightPart, true);
      if (leftGroups == null || rightGroups == null) {
        return null;
      }
      if (leftGroups.length + rightGroups.length >= 8) {
        return null;
      }
    } else {
      leftGroups = parseIpv6Groups(ip, true);
      if (leftGroups == null || leftGroups.length != 8) {
        return null;
      }
      rightGroups = new int[0];
    }

    final byte[] out = new byte[16];
    int pos = 0;
    for (int group : leftGroups) {
      out[pos++] = (byte) (group >>> 8);
      out[pos++] = (byte) group;
    }
    final int zeroGroups = 8 - leftGroups.length - rightGroups.length;
    pos += zeroGroups * 2;
    for (int group : rightGroups) {
      out[pos++] = (byte) (group >>> 8);
      out[pos++] = (byte) group;
    }
    return out;
  }

  private static int[] parseIpv6Groups(String part, boolean allowEmbeddedIpv4) {
    if (part.isEmpty() || part.charAt(0) == ':' || part.charAt(part.length() - 1) == ':') {
      return null;
    }

    final String[] tokens = part.split(":", -1);
    final int lastIdx = tokens.length - 1;
    byte[] embeddedIpv4 = null;

    if (tokens[lastIdx].indexOf('.') >= 0) {
      if (!allowEmbeddedIpv4) {
        return null;
      }
      embeddedIpv4 = parseIpv4(tokens[lastIdx]);
      if (embeddedIpv4 == null) {
        return null;
      }
    }

    final int hexCount = embeddedIpv4 != null ? tokens.length - 1 : tokens.length;
    final int totalGroups = hexCount + (embeddedIpv4 != null ? 2 : 0);
    if (totalGroups > 8) {
      return null;
    }

    final int[] groups = new int[totalGroups];
    for (int i = 0; i < hexCount; i++) {
      final int value = parseHexGroup(tokens[i]);
      if (value < 0) {
        return null;
      }
      groups[i] = value;
    }

    if (embeddedIpv4 != null) {
      groups[hexCount] = ((embeddedIpv4[0] & 0xFF) << 8) | (embeddedIpv4[1] & 0xFF);
      groups[hexCount + 1] = ((embeddedIpv4[2] & 0xFF) << 8) | (embeddedIpv4[3] & 0xFF);
    }

    return groups;
  }

  private static int parseHexGroup(String token) {
    final int len = token.length();
    if (len < 1 || len > 4) {
      return -1;
    }
    int value = 0;
    for (int i = 0; i < len; i++) {
      final int digit = Character.digit(token.charAt(i), 16);
      if (digit < 0) {
        return -1;
      }
      value = (value << 4) | digit;
    }
    return value;
  }
}
