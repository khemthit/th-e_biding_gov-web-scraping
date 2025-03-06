package com.example.web_scraper;

import static com.example.web_scraper.Utility.*;
import java.nio.charset.StandardCharsets;
import java.awt.image.BufferedImage;
import java.net.HttpURLConnection;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import org.json.JSONObject;
import org.json.JSONArray;
import java.util.Scanner;
import java.util.Base64;
import java.net.URL;
import java.io.*;

public class CaptchaVerifier {

    private static final Logger logger = createLogger(CaptchaVerifier.class);
    private static final String API_KEY = EnvLoader.get("GEMINI_API_KEY");
    private static final String API_URL = EnvLoader.get("GEMINI_API_URL") + "?key=" + API_KEY;
    private static final String PROMPT = EnvLoader.get("PROMPT") != null
            ? EnvLoader.get("PROMPT")
            : "What do you see? (Only output the extracted text in plain format & text without spacing)";
    private static final String IMAGE_FORMAT = "png";
    private static final String MIME_TYPE = "image/png";

    private static String encodeImageToBase64(BufferedImage image, String format) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(image, format, baos);
            return Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (IOException e) {
            logger.severe("❌ Error encoding image: " + e.getMessage());
            return null;
        }
    }

    public static String verify(BufferedImage captchaImage) {
        String base64Captcha = encodeImageToBase64(captchaImage, IMAGE_FORMAT);
        if (base64Captcha == null) {
            return null;
        }

        String requestBody = buildJsonRequest(base64Captcha, MIME_TYPE);

        try {
            String jsonResponse = sendHttpPostRequest(API_URL, requestBody);
            if (jsonResponse != null) {
                return extractTextFromJson(jsonResponse);
            }
        } catch (Exception e) {
            logger.severe("❌ Error in verification process: " + e.getMessage());
        }
        return null;
    }

    private static String buildJsonRequest(String base64Captcha, String mimeType) {
        return new StringBuilder()
                .append("{")
                .append("\"contents\": [{")
                .append("  \"parts\": [")
                .append("    {\"text\": \"").append(PROMPT).append("\"},")
                .append("    {\"inline_data\": {")
                .append("        \"mime_type\": \"").append(mimeType).append("\",")
                .append("        \"data\": \"").append(base64Captcha).append("\"")
                .append("    }}")
                .append("  ]")
                .append("}]")
                .append("}")
                .toString();
    }

    private static String sendHttpPostRequest(String urlString, String requestBody) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(urlString).openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("Accept", "application/json");
        connection.setDoOutput(true);

        // Send request
        try (OutputStream os = connection.getOutputStream()) {
            os.write(requestBody.getBytes(StandardCharsets.UTF_8));
        }

        int responseCode = connection.getResponseCode();
        if (responseCode == HttpURLConnection.HTTP_OK) {
            return readStream(connection.getInputStream());
        } else {
            logger.severe("❌ API Error: " + responseCode);
            logger.severe("API Response: " + readStream(connection.getErrorStream()));
            return null;
        }
    }

    private static String readStream(InputStream stream) throws IOException {
        if (stream == null)
            return "No response";
        try (Scanner scanner = new Scanner(stream, StandardCharsets.UTF_8)) {
            return scanner.useDelimiter("\\A").hasNext() ? scanner.next() : "";
        }
    }

    private static String extractTextFromJson(String jsonResponse) {
        try {
            JSONObject jsonObject = new JSONObject(jsonResponse);
            JSONArray candidates = jsonObject.optJSONArray("candidates");
            if (candidates != null && candidates.length() > 0) {
                JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
                if (content != null) {
                    JSONArray parts = content.optJSONArray("parts");
                    if (parts != null && parts.length() > 0) {
                        return parts.getJSONObject(0).optString("text", null);
                    }
                }
            }
        } catch (Exception e) {
            logger.severe("❌ Error parsing JSON response: " + e.getMessage());
        }
        return null;
    }
}