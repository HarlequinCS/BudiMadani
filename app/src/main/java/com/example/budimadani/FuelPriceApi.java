package com.example.budimadani;

import androidx.annotation.NonNull;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Fetches live Malaysian fuel prices from the official open data API.
 *
 * @see <a href="https://data.gov.my/data-catalogue/fuelprice">fuelprice dataset</a>
 */
public final class FuelPriceApi {

    private static final String BASE_URL =
            "https://api.data.gov.my/data-catalogue?id=fuelprice&limit=20&sort=-date";

    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build();

    private FuelPriceApi() {
    }

    @NonNull
    public static FuelPrices fetchLatest() throws IOException, JSONException {
        Request request = new Request.Builder()
                .url(BASE_URL)
                .get()
                .header("Accept", "application/json")
                .header("User-Agent", "BudiMadani/1.0 (Android)")
                .build();

        try (Response response = CLIENT.newCall(request).execute()) {
            if (response.body() == null) {
                throw new IOException("Empty response body");
            }
            String body = response.body().string();
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code() + ": " + body);
            }
            return parse(body);
        }
    }

    @NonNull
    private static FuelPrices parse(@NonNull String json) throws JSONException {
        JSONArray rows = new JSONArray(json);
        if (rows.length() == 0) {
            throw new JSONException("No fuel price records returned");
        }

        JSONObject row = findLatestLevelRow(rows);
        String date = row.getString("date");
        double ron95 = row.getDouble("ron95");
        double ron97 = row.getDouble("ron97");
        double diesel = row.getDouble("diesel");

        double budi95 = row.optDouble("ron95_budi95", Double.NaN);
        if (Double.isNaN(budi95) || budi95 <= 0) {
            budi95 = row.optDouble("ron95_skps", 2.05);
        }

        return new FuelPrices(date, ron95, ron97, diesel, budi95);
    }

    /** Newest row where series_type is "level" (actual RM/L pump prices). */
    @NonNull
    private static JSONObject findLatestLevelRow(@NonNull JSONArray rows) throws JSONException {
        JSONObject best = null;
        String bestDate = "";

        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            if (!"level".equalsIgnoreCase(row.optString("series_type"))) {
                continue;
            }
            String date = row.optString("date", "");
            if (best == null || date.compareTo(bestDate) > 0) {
                best = row;
                bestDate = date;
            }
        }

        if (best != null) {
            return best;
        }

        // Fallback: first row (API returns newest first when sort=-date)
        return rows.getJSONObject(0);
    }
}
