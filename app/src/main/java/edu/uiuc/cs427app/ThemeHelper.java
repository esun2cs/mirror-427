package edu.uiuc.cs427app;

import android.graphics.Color;
import android.util.Log;
import org.json.JSONObject;


/**
 * Helper class for generating and parsing LLM-driven UI themes.
 * Provides utilities to build prompts for the Gemini API, parse the
 * JSON response into color values, and supply a default fallback theme
 * when the API call fails.
 */
public class ThemeHelper {

    /** Log tag for debug and error messages. */
    private static final String TAG = "ThemeHelper";

    /** Default background color (white) used when LLM generation fails. */
    private static final int DEFAULT_BACKGROUND = Color.parseColor("#FFFFFF");

    /** Default text color (black) used when LLM generation fails. */
    private static final int DEFAULT_TEXT = Color.parseColor("#000000");

    /** Default accent color (purple) used when LLM generation fails. */
    private static final int DEFAULT_ACCENT = Color.parseColor("#6200EE");

    /**
     * Data class holding the three color values that define a generated theme.
     * Colors are stored as Android color ints (packed ARGB).
     */
    public static class Theme {
        /** Background color for the main layout. */
        public int backgroundColor;

        /** Primary text color. */
        public int textColor;

        /** Accent color used for buttons and highlights. */
        public int accentColor;

        /**
         * Constructs a Theme with the given color values.
         *
         * @param bg     the background color int
         * @param text   the text color int
         * @param accent the accent color int
         */
        public Theme(int bg, int text, int accent) {
            this.backgroundColor = bg;
            this.textColor = text;
            this.accentColor = accent;
        }
    }

    /**
     * Builds the prompt string to send to the Gemini API.
     * Instructs the model to return only valid JSON with hex color values
     * for backgroundColor, textColor, and accentColor.
     *
     * @param description the user's natural language theme description
     * @return the formatted prompt string
     */
    public static String buildPrompt(String description) {
        return "You are a UI theme generator. The user wants a theme described as: \""
                + description + "\". "
                + "Respond ONLY with a valid JSON object, no extra text, no markdown. "
                + "The JSON must have exactly these keys: "
                + "\"backgroundColor\" (hex), \"textColor\" (hex), \"accentColor\" (hex). "
                + "Example: {\"backgroundColor\": \"#1A1A2E\", \"textColor\": \"#E0E0E0\", \"accentColor\": \"#FF6F61\"}";
    }

    /**
     * Parses a JSON string returned by the Gemini API into a {@link Theme} object.
     * Strips markdown code fences if present (e.g., {@code ```json ... ```}).
     * Falls back to the default theme if parsing fails for any reason.
     *
     * @param json the raw text response from the Gemini API
     * @return a parsed Theme, or the default theme on failure
     */
    public static Theme parseTheme(String json) {
        try {
            String cleaned = json.trim()
                    .replace("```json", "")
                    .replace("```", "")
                    .trim();
            JSONObject obj = new JSONObject(cleaned);
            int bg = Color.parseColor(obj.getString("backgroundColor"));
            int text = Color.parseColor(obj.getString("textColor"));
            int accent = Color.parseColor(obj.getString("accentColor"));
            return new Theme(bg, text, accent);
        } catch (Exception e) {
            Log.e(TAG, "Failed to parse LLM theme, using default", e);
            return getDefaultTheme();
        }
    }

    /**
     * Returns the default fallback theme (white background, black text,
     * purple accent) used when LLM generation fails or is unavailable.
     *
     * @return a Theme with default color values
     */
    public static Theme getDefaultTheme() {
        return new Theme(DEFAULT_BACKGROUND, DEFAULT_TEXT, DEFAULT_ACCENT);
    }
}
