package com.example.web_scraper;

import static com.example.web_scraper.Utility.*;
import java.util.logging.Logger;
import java.util.Properties;
import java.io.*;

public class EnvLoader {
    private static final Properties properties = new Properties();
    private static final Logger logger = createLogger(EnvLoader.class);

    static {
        File envFile = new File(System.getProperty("user.dir"), ".env");

        if (!envFile.exists()) {
            logger.severe("⚠️ .env file not found at " + envFile.getAbsolutePath());
            System.exit(1);
        }

        try (FileInputStream fileInputStream = new FileInputStream(envFile);
             InputStreamReader reader = new InputStreamReader(fileInputStream)) {

            properties.load(reader);
            logger.info("✅ .env file loaded successfully!");

        } catch (IOException e) {
            logger.severe("❌ Error loading .env file: " + e.getMessage());
        }
    }

    public static String get(String key) {
        String value = properties.getProperty(key);
        if (value == null) {
            logger.warning("⚠️ Warning: Key '" + key + "' not found in .env file.");
        }
        return value;
    }
}