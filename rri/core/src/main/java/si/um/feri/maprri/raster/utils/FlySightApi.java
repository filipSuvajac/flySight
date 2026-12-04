package si.um.feri.maprri.raster.utils;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class FlySightApi {

    public static final String DEFAULT_BASE_URL = "http://localhost:3000";

    private final String baseUrl;
    private String token;

    public FlySightApi(String baseUrl) {
        URI uri = URI.create(baseUrl);
        String host = uri.getHost();
        boolean loopback = "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host) || "[::1]".equals(host);
        if (host == null || uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null
            || !("https".equalsIgnoreCase(uri.getScheme()) || ("http".equalsIgnoreCase(uri.getScheme()) && loopback))) {
            throw new IllegalArgumentException("FLYSIGHT_API_URL must use HTTPS, except for a local loopback backend.");
        }
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public static FlySightApi fromEnvironment() {
        String url = System.getenv("FLYSIGHT_API_URL");
        return new FlySightApi(url == null || url.trim().isEmpty() ? DEFAULT_BASE_URL : url.trim());
    }

    public void login(String email, String password) throws IOException {
        JsonValue body = new JsonValue(JsonValue.ValueType.object);
        body.addChild("email", new JsonValue(email));
        body.addChild("password", new JsonValue(password));

        HttpURLConnection connection = open("/auth/login", "POST");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setDoOutput(true);
        try (OutputStream out = connection.getOutputStream()) {
            out.write(body.toJson(JsonWriter.OutputType.json).getBytes(StandardCharsets.UTF_8));
        }

        JsonValue response = new JsonReader().parse(readResponse(connection));
        token = response.getString("token");
    }

    public List<Observation> fetchObservations() throws IOException {
        if (token == null) {
            throw new IllegalStateException("Not logged in");
        }

        HttpURLConnection connection = open("/api/visualization/observations", "GET");
        connection.setRequestProperty("Authorization", "Bearer " + token);

        JsonValue rows = new JsonReader().parse(readResponse(connection)).get("observations");
        if (rows == null || !rows.isArray()) throw new IOException("Missing observations array");
        List<Observation> observations = new ArrayList<>();
        for (JsonValue row : rows) {
            double lat = row.getDouble("latitude", Double.NaN);
            double lng = row.getDouble("longitude", Double.NaN);
            if (!Double.isFinite(lat) || !Double.isFinite(lng) || Math.abs(lat) > 85.051129 || Math.abs(lng) > 180) {
                continue;
            }
            observations.add(new Observation(
                row.getLong("observationId", 0),
                row.getString("speciesName", ""),
                row.getString("locationName", ""),
                row.getString("eventDate", ""),
                row.getInt("observedCount", 1),
                new Geolocation(lat, lng)
            ));
        }
        return observations;
    }

    private HttpURLConnection open(String path, String method) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) URI.create(baseUrl + path).toURL().openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setRequestMethod(method);
        connection.setRequestProperty("Accept", "application/json");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(30000);
        return connection;
    }

    private static String readResponse(HttpURLConnection connection) throws IOException {
        try {
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                throw new IOException("HTTP " + status + " " + connection.getURL().getPath());
            }
            return readAll(connection.getInputStream());
        } finally {
            connection.disconnect();
        }
    }

    private static String readAll(InputStream stream) throws IOException {
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            char[] buffer = new char[8192];
            int read;
            while ((read = reader.read(buffer)) != -1) {
                builder.append(buffer, 0, read);
            }
        }
        return builder.toString();
    }

    public static class Observation {
        public final long id;
        public final String speciesName;
        public final String locationName;
        public final String eventDate;
        public final int observedCount;
        public final Geolocation geolocation;

        public Observation(long id, String speciesName, String locationName, String eventDate, int observedCount, Geolocation geolocation) {
            this.id = id;
            this.speciesName = speciesName;
            this.locationName = locationName;
            this.eventDate = eventDate;
            this.observedCount = observedCount;
            this.geolocation = geolocation;
        }
    }
}
