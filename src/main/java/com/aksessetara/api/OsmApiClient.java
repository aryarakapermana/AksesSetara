package com.aksessetara.api;

import com.aksessetara.util.DistanceCalculator;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * HTTP client for OSRM Routing API and OpenStreetMap Nominatim Geocoding API.
 * Falls back gracefully to Haversine straight-line estimates when offline.
 */
public class OsmApiClient {

    public record RouteResult(List<double[]> coordinates, double distanceMeters, boolean liveOsrmRoute) {
    }

    public record GeocodeResult(String displayName, double latitude, double longitude) {
    }

    private static final String OSRM_BASE = "https://router.project-osrm.org/route/v1/foot/";
    private static final String NOMINATIM_BASE = "https://nominatim.openstreetmap.org/search";
    private static final Duration TIMEOUT = Duration.ofSeconds(6);

    private final HttpClient httpClient;

    public OsmApiClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(TIMEOUT)
                .build();
    }

    public RouteResult fetchWalkingRoute(double fromLat, double fromLng, double toLat, double toLng) {
        String url = String.format(Locale.US,
                "%s%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson",
                OSRM_BASE, fromLng, fromLat, toLng, toLat);

        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(TIMEOUT)
                .header("User-Agent", "AksesSetara-Desktop/1.0")
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
                JsonArray routes = root.getAsJsonArray("routes");
                if (routes != null && !routes.isEmpty()) {
                    JsonObject first = routes.get(0).getAsJsonObject();
                    double distance = first.get("distance").getAsDouble();
                    JsonArray coords = first.getAsJsonObject("geometry").getAsJsonArray("coordinates");
                    List<double[]> points = new ArrayList<>();
                    for (JsonElement el : coords) {
                        JsonArray pair = el.getAsJsonArray();
                        // GeoJSON stores [lng, lat]; Leaflet expects [lat, lng]
                        points.add(new double[]{pair.get(1).getAsDouble(), pair.get(0).getAsDouble()});
                    }
                    if (!points.isEmpty()) {
                        return new RouteResult(points, distance, true);
                    }
                }
            }
        } catch (IOException | RuntimeException ignored) {
            // Fall back to direct Haversine segment below when offline
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        double straightDistance = DistanceCalculator.distanceMeters(fromLat, fromLng, toLat, toLng);
        List<double[]> fallback = List.of(new double[]{fromLat, fromLng}, new double[]{toLat, toLng});
        return new RouteResult(fallback, straightDistance, false);
    }

    public Optional<GeocodeResult> searchLocation(String query) {
        if (query == null || query.isBlank()) {
            return Optional.empty();
        }
        String encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);
        URI uri = URI.create(NOMINATIM_BASE + "?format=json&limit=1&countrycodes=id&q=" + encoded);

        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(TIMEOUT)
                .header("User-Agent", "AksesSetara-Desktop/1.0")
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                JsonArray array = JsonParser.parseString(response.body()).getAsJsonArray();
                if (!array.isEmpty()) {
                    JsonObject item = array.get(0).getAsJsonObject();
                    return Optional.of(new GeocodeResult(
                            item.get("display_name").getAsString(),
                            Double.parseDouble(item.get("lat").getAsString()),
                            Double.parseDouble(item.get("lon").getAsString())
                    ));
                }
            }
        } catch (IOException | RuntimeException ignored) {
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return Optional.empty();
    }
}
