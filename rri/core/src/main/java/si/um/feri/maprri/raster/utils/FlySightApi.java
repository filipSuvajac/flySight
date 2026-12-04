package si.um.feri.maprri.raster.utils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class FlySightApi {

    public static final String DEFAULT_BASE_URL = "http://68.210.204.107";

    private final String baseUrl;
    private String token;

    public FlySightApi(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public static FlySightApi fromEnvironment() {
        String url = System.getenv("FLYSIGHT_API_URL");
        return new FlySightApi(url == null || url.trim().isEmpty() ? DEFAULT_BASE_URL : url.trim());
    }

    public void login(String email, String password) throws IOException {
        JSONObject body = new JSONObject();
        body.put("email", email);
        body.put("password", password);

        HttpURLConnection connection = open("/auth/login", "POST");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setDoOutput(true);
        try (OutputStream out = connection.getOutputStream()) {
            out.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }

        JSONObject response = new JSONObject(readResponse(connection));
        token = response.getString("token");
    }

    public List<Observation> fetchObservations() throws IOException {
        if (token == null) {
            throw new IllegalStateException("Not logged in");
        }

        HttpURLConnection connection = open("/api/visualization/observations", "GET");
        connection.setRequestProperty("Authorization", "Bearer " + token);

        JSONArray rows = new JSONObject(readResponse(connection)).getJSONArray("observations");
        List<Observation> observations = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            double lat = row.optDouble("latitude");
            double lng = row.optDouble("longitude");
            if (Double.isNaN(lat) || Double.isNaN(lng)) {
                continue;
            }
            observations.add(new Observation(
                row.optLong("observationId"),
                row.optString("speciesName", ""),
                row.optString("locationName", ""),
                row.optInt("observedCount", 1),
                new Geolocation(lat, lng)
            ));
        }
        return observations;
    }

    private HttpURLConnection open(String path, String method) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(baseUrl + path).openConnection();
        connection.setRequestMethod(method);
        connection.setRequestProperty("Accept", "application/json");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(30000);
        return connection;
    }

    private static String readResponse(HttpURLConnection connection) throws IOException {
        int status = connection.getResponseCode();
        InputStream stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
        String text = stream == null ? "" : readAll(stream);
        connection.disconnect();
        if (status >= 400) {
            throw new IOException("HTTP " + status + " " + connection.getURL().getPath() + ": " + text);
        }
        return text;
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
        public final int observedCount;
        public final Geolocation geolocation;

        public Observation(long id, String speciesName, String locationName, int observedCount, Geolocation geolocation) {
            this.id = id;
            this.speciesName = speciesName;
            this.locationName = locationName;
            this.observedCount = observedCount;
            this.geolocation = geolocation;
        }
    }
}
