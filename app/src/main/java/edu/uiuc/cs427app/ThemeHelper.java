package edu.uiuc.cs427app;

import android.graphics.Color;
import android.util.Log;
import org.json.JSONObject;


//helper class for generating and parsing llm driven ui themes
public class ThemeHelper {

    private static final String TAG = "ThemeHelper";

    //Default background color used when LLM fails
    private static final int DEFAULT_BACKGROUND = Color.parseColor("#FFFFFF");
    // Default text color used when LLM fails
    private static final int DEFAULT_TEXT = Color.parseColor("#000000");
    // Default accent color used when LLM fails
    private static final int DEFAULT_ACCENT = Color.parseColor("#6200EE");


    //data class holding all color values for a generated theme
    public static class Theme {
        public int backgroundColor;
        public int textColor;
        public int accentColor;


        public Theme(int bg, int text, int accent) {
            this.backgroundColor = bg;
            this.textColor = text;
            this.accentColor = accent;
        }
    }


    //builds prompt string to send to gemini api
    // Instructs the model to return only valid JSON with hex color values
    public static String buildPrompt(String description) {
        return "You are a UI theme generator. The user wants a theme described as: \""
                + description + "\". "
                + "Respond ONLY with a valid JSON object, no extra text, no markdown. "
                + "The JSON must have exactly these keys: "
                + "\"backgroundColor\" (hex), \"textColor\" (hex), \"accentColor\" (hex). "
                + "Example: {\"backgroundColor\": \"#1A1A2E\", \"textColor\": \"#E0E0E0\", \"accentColor\": \"#FF6F61\"}";
    }


    // Parses a JSON string returned by Gemini into a Theme object
    // Falls back to the default theme if parsing fails for any reason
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


    //returns to default backup theme when llm generation fails
    public static Theme getDefaultTheme() {
        return new Theme(DEFAULT_BACKGROUND, DEFAULT_TEXT, DEFAULT_ACCENT);
    }
}
