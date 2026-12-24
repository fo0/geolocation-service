package me.fo0.geolocation.service.config;

import com.maxmind.db.Network;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.ToStringSerializer;

@Configuration
public class JacksonConfiguration {

  static {
    // Document the network as the string it is in the response. Without this, springdoc fails on the
    // sealed InetAddress inside Network and drops the whole response schema of /details.
    SpringDocUtils.getConfig().replaceWithClass(Network.class, String.class);
  }

  /**
   * geoip2 declares the string form of {@link Network} with a Jackson 2 databind annotation, which
   * Jackson 3 ignores. Without this module {@code traits.network} would become a JSON object.
   */
  @Bean
  public JacksonModule geoIpJacksonModule() {
    return new SimpleModule("geoip2").addSerializer(Network.class, ToStringSerializer.instance);
  }

}
