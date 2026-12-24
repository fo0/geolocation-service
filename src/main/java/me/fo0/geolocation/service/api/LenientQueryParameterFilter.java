package me.fo0.geolocation.service.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Since version 11, Tomcat answers a query string it cannot decode (e.g. {@code ?ip=fe80::1%eth0})
 * with HTTP 400. Any value of {@code ip} has to get a regular answer, so in that case the query
 * string is read again and only the undecodable parameters are skipped, as Tomcat 10 did.
 */
@Component
public class LenientQueryParameterFilter extends OncePerRequestFilter {

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
      FilterChain chain) throws ServletException, IOException {
    try {
      request.getParameterMap();
    } catch (IllegalStateException e) {
      chain.doFilter(new LenientRequest(request), response);
      return;
    }
    chain.doFilter(request, response);
  }

  private static Map<String, String[]> parse(String query) {
    final MultiValueMap<String, String> parameters = new LinkedMultiValueMap<>();
    for (String pair : StringUtils.tokenizeToStringArray(query, "&", false, true)) {
      final int separator = pair.indexOf('=');
      try {
        final String name = decode(separator < 0 ? pair : pair.substring(0, separator));
        if (!name.isEmpty()) {
          parameters.add(name, separator < 0 ? "" : decode(pair.substring(separator + 1)));
        }
      } catch (IllegalArgumentException e) {
        // invalid percent-encoding: skip this parameter
      }
    }
    final Map<String, String[]> result = new LinkedHashMap<>();
    parameters.forEach((name, values) -> result.put(name, values.toArray(String[]::new)));
    return Collections.unmodifiableMap(result);
  }

  private static String decode(String value) {
    return URLDecoder.decode(value, StandardCharsets.UTF_8);
  }

  private static final class LenientRequest extends HttpServletRequestWrapper {

    private final Map<String, String[]> parameters;

    private LenientRequest(HttpServletRequest request) {
      super(request);
      this.parameters = parse(request.getQueryString());
    }

    @Override
    public String getParameter(String name) {
      final String[] values = parameters.get(name);
      return values == null ? null : values[0];
    }

    @Override
    public String[] getParameterValues(String name) {
      return parameters.get(name);
    }

    @Override
    public Map<String, String[]> getParameterMap() {
      return parameters;
    }

    @Override
    public Enumeration<String> getParameterNames() {
      return Collections.enumeration(parameters.keySet());
    }
  }

}
