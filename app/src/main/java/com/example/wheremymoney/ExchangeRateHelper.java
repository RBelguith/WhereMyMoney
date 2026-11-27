package com.example.wheremymoney;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

/**
 * Intégration d'une API externe : taux de change officiels (exchangerate-api.com).
 * Aucune clé d'API n'est nécessaire. Le réseau est appelé hors du fil UI.
 */
public final class ExchangeRateHelper {

    private static final String ENDPOINT = "https://open.er-api.com/v6/latest/TND";

    public interface Callback {
        void onResult(String text);
    }

    private ExchangeRateHelper() { }

    public static void load(final Callback callback) {
        new Thread(() -> {
            final String result = fetch();
            new Handler(Looper.getMainLooper()).post(() -> callback.onResult(result));
        }).start();
    }

    private static String fetch() {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(ENDPOINT).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);

            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return null;
            }

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream()));
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
            reader.close();

            JSONObject json = new JSONObject(body.toString());
            if (!"success".equals(json.optString("result"))) {
                return null;
            }
            JSONObject rates = json.getJSONObject("rates");
            double usd = rates.getDouble("USD");
            double eur = rates.getDouble("EUR");
            return String.format(Locale.getDefault(), "1 DT = %.3f USD  •  %.3f EUR", usd, eur);
        } catch (Exception e) {
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
