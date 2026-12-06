package me.fo0.geolocation.service.api;

import com.maxmind.geoip2.model.CountryResponse;
import lombok.RequiredArgsConstructor;
import me.fo0.geolocation.service.GeoLocationService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class GeoApi {
  private final GeoLocationService service;

  @GetMapping(produces = MediaType.TEXT_PLAIN_VALUE)
  public String getByIp(@RequestParam(defaultValue = "") String ip) {
    return service.countryIsoCode(ip);
  }

  @GetMapping("details")
  public ResponseEntity<CountryResponse> getDetailsByIp(@RequestParam(defaultValue = "") String ip) {
    return ResponseEntity.ofNullable(service.countryResponse(ip));
  }

}
