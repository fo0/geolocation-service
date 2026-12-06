package me.fo0.geolocation.service.config;

import static me.fo0.geolocation.service.config.GeoDbProperties.PROPERTY_PREFIX;

import com.maxmind.db.CHMCache;
import com.maxmind.geoip2.DatabaseReader;
import java.io.IOException;
import java.io.InputStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

@Configuration
@ConditionalOnProperty(prefix = PROPERTY_PREFIX, value = {"enabled"}, matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class GeoDbConfiguration {
  private final GeoDbProperties properties;

  @Bean
  public DatabaseReader geoIpDatabaseReader() throws IOException {
    final Resource database = properties.getDatabase();
    if (database == null) {
      throw new IllegalStateException("Property '" + PROPERTY_PREFIX + ".database' must be configured");
    }
    log.info("loading database: {}", database.getURI());
    try (InputStream inputStream = database.getInputStream()) {
      return new DatabaseReader.Builder(inputStream)
          .withCache(new CHMCache())
          .build();
    }
  }

}