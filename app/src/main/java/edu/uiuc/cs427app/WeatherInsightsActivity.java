package edu.uiuc.cs427app;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Displays LLM-generated weather insights for a selected city.
 *
 * On launch, calls the Gemini API to generate context-relevant questions
 * based on current weather data. Each question is shown as a button. When
 * tapped, Gemini is prompted again with the weather data and the chosen
 * question, and the response is displayed on screen.
 */
public class WeatherInsightsActivity extends AppCompatActivity {

    private static final String TAG = "WeatherInsightsActivity";

    private TextView tvInsightsStatus;
    private LinearLayout questionsContainer;
    private TextView tvAnswerLabel;
    private TextView tvAnswer;

    /** Weather data received from {@link WeatherActivity} via Intent extras. */
    private String city;
    private double temperature;
    private String weatherDesc;
    private int humidity;
    private double windSpeed;

    private int bgColor, textColor, accentColor;

    /**
     * Extracts weather data from the launching Intent, initializes the UI,
     * and kicks off LLM question generation.
     *
     * @param savedInstanceState the saved instance state bundle, or null
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_weather_insights);

        city = getIntent().getStringExtra("city");
        temperature = getIntent().getDoubleExtra("temperature", 0);
        weatherDesc = getIntent().getStringExtra("weatherDesc");
        humidity = getIntent().getIntExtra("humidity", 0);
        windSpeed = getIntent().getDoubleExtra("windSpeed", 0);

        // Get theme colors from intent
        bgColor = getIntent().getIntExtra("bgColor", 0xFFFFFFFF);
        textColor = getIntent().getIntExtra("textColor", 0xFF000000);
        accentColor = getIntent().getIntExtra("accentColor", 0xFF6200EE);

        tvInsightsStatus = findViewById(R.id.tvInsightsStatus);
        questionsContainer = findViewById(R.id.questionsContainer);
        tvAnswerLabel = findViewById(R.id.tvAnswerLabel);
        tvAnswer = findViewById(R.id.tvAnswer);

        TextView insightsTitle = findViewById(R.id.insightsTitle);
        insightsTitle.setText("Weather Insights for " + city);

        // Apply theme colors
        findViewById(R.id.insightsScrollView).setBackgroundColor(bgColor);
        insightsTitle.setTextColor(textColor);
        tvInsightsStatus.setTextColor(textColor);
        tvAnswerLabel.setTextColor(textColor);
        tvAnswer.setTextColor(textColor);

        generateQuestions();
    }

    /**
     * Builds a plain-text summary of the current weather data for use
     * as context in Gemini prompts.
     */
    private String buildWeatherContext() {
        return "Today's weather in " + city + " is " + weatherDesc
                + ", temperature " + temperature + "°C"
                + ", humidity " + humidity + "%"
                + ", wind speed " + windSpeed + " m/s.";
    }

    /**
     * Prompts Gemini to produce two context-specific questions based on
     * the weather data. Each question is rendered as a tappable button.
     */
    private void generateQuestions() {
        String apiKey = BuildConfig.GEMINI_API_KEY;
        String weatherContext = buildWeatherContext();

        String prompt = weatherContext
                + " Please generate exactly 2 context-specific questions that a user might ask"
                + " to help them make decisions about their day based on this weather."
                + " Respond ONLY with a JSON array of exactly 2 question strings, no extra text, no markdown."
                + " Example: [\"What should I wear today?\", \"Is it a good day for outdoor activities?\"]";

        callGemini(apiKey, prompt, new GeminiCallback() {
            /** Parses the LLM response JSON into question buttons. */
            @Override
            public void onSuccess(String result) {
                try {
                    String cleaned = result.trim()
                            .replace("```json", "")
                            .replace("```", "")
                            .trim();
                    JSONArray questions = new JSONArray(cleaned);
                    runOnUiThread(() -> {
                        tvInsightsStatus.setVisibility(View.GONE);
                        for (int i = 0; i < questions.length(); i++) {
                            try {
                                String question = questions.getString(i);
                                Button btn = new Button(WeatherInsightsActivity.this);
                                btn.setText(question);
                                btn.setTextSize(14);
                                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.MATCH_PARENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT);
                                params.setMargins(0, 12, 0, 0);
                                btn.setLayoutParams(params);
                                btn.setBackgroundColor(accentColor);
                                btn.setTextColor(bgColor);
                                btn.setOnClickListener(v -> fetchAnswer(question));
                                questionsContainer.addView(btn);
                            } catch (Exception ignored) {}
                        }
                    });
                } catch (Exception e) {
                    Log.e(TAG, "Failed to parse questions: " + e.getMessage(), e);
                    runOnUiThread(() ->
                            tvInsightsStatus.setText("Failed to generate questions. Please try again."));
                }
            }

            /** Shows an error message if question generation fails. */
            @Override
            public void onFailure(String error) {
                runOnUiThread(() ->
                        tvInsightsStatus.setText("Failed to generate questions. Please try again."));
            }
        });
    }

    /**
     * Sends the selected question plus weather context to Gemini and
     * displays the response in the answer area.
     *
     * @param question the user-selected question string
     */
    private void fetchAnswer(String question) {
        tvAnswerLabel.setVisibility(View.VISIBLE);
        tvAnswer.setVisibility(View.VISIBLE);
        tvAnswer.setText("Loading answer...");

        String apiKey = BuildConfig.GEMINI_API_KEY;
        String weatherContext = buildWeatherContext();

        String prompt = weatherContext
                + " Question: " + question
                + " Please provide a helpful, concise answer based on the weather data.";

        callGemini(apiKey, prompt, new GeminiCallback() {
            /** Displays the LLM answer on screen. */
            @Override
            public void onSuccess(String result) {
                runOnUiThread(() -> tvAnswer.setText(result.trim()));
            }

            /** Shows an error message if the answer request fails. */
            @Override
            public void onFailure(String error) {
                runOnUiThread(() -> tvAnswer.setText("Failed to get answer. Please try again."));
            }
        });
    }

    /**
     * Executes a Gemini API call on a background thread and delivers
     * the result text via the provided callback.
     *
     * @param apiKey   the Gemini API key from BuildConfig
     * @param prompt   the full prompt to send
     * @param callback success/failure handler
     */
    private void callGemini(String apiKey, String prompt, GeminiCallback callback) {
        new Thread(() -> {
            try {
                String urlStr = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + apiKey;
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                String requestBody = "{\"contents\":[{\"parts\":[{\"text\":\""
                        + prompt.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
                        + "\"}]}]}";

                OutputStream os = conn.getOutputStream();
                os.write(requestBody.getBytes("UTF-8"));
                os.close();

                int responseCode = conn.getResponseCode();
                BufferedReader br = new BufferedReader(new InputStreamReader(
                        responseCode >= 400 ? conn.getErrorStream() : conn.getInputStream(),
                        "UTF-8"));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    response.append(line);
                }
                br.close();

                if (responseCode >= 400) {
                    throw new RuntimeException("Gemini API returned HTTP " + responseCode);
                }

                JSONObject json = new JSONObject(response.toString());
                String resultText = json
                        .getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text");

                callback.onSuccess(resultText);

            } catch (Exception e) {
                Log.e(TAG, "Gemini API call failed: " + e.getMessage(), e);
                callback.onFailure(e.getMessage());
            }
        }).start();
    }

    /** Callback interface for asynchronous Gemini API calls. */
    private interface GeminiCallback {
        /** Called when the API call succeeds with the response text. */
        void onSuccess(String result);
        /** Called when the API call fails with an error message. */
        void onFailure(String error);
    }
}
