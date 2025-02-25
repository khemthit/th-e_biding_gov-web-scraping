package com.example.web_scrapergov_egp;

import java.io.*;
import java.util.Properties;

public class EnvLoader {
    private static final Properties properties = new Properties();

    static {
        File envFile = new File(System.getProperty("user.dir"), ".env");

        if (!envFile.exists()) {
            System.err.println("⚠️ .env file not found at " + envFile.getAbsolutePath());
            System.exit(1);
        }

        try (FileInputStream fileInputStream = new FileInputStream(envFile);
             InputStreamReader reader = new InputStreamReader(fileInputStream)) {

            properties.load(reader);
            System.out.println("✅ .env file loaded successfully!");

        } catch (IOException e) {
            System.err.println("❌ Error loading .env file: " + e.getMessage());
        }
    }

    public static String get(String key) {
        String value = properties.getProperty(key);
        if (value == null) {
            System.err.println("⚠️ Warning: Key '" + key + "' not found in .env file.");
        }
        return value;
    }
}



