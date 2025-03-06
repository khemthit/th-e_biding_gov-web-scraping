package com.example.web_scraper;

import java.time.format.DateTimeFormatter;
import java.util.logging.ConsoleHandler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.time.LocalDate;
import java.util.Locale;

public class Utility {
    public static Logger createLogger(Class<?> clazz) {
        Logger logger = Logger.getLogger(clazz.getSimpleName());
        logger.setUseParentHandlers(false);

        ConsoleHandler handler = new ConsoleHandler();
        handler.setFormatter(new java.util.logging.Formatter() {
            private final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm:ss");

            @Override
            public String format(LogRecord record) {
                String dateTime = java.time.LocalDateTime.now()
                                    .format(DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm:ss"));
                return String.format("%s %s %s: %s%n",
                                     dateTime,
                                     record.getLoggerName().substring(record.getLoggerName().lastIndexOf('.') + 1),
                                     record.getLevel(),
                                     formatMessage(record));
            }
        });

        if (logger.getHandlers().length == 0) {
            logger.setUseParentHandlers(false);
            logger.addHandler(handler);
        }

        return logger;
    }

    public static String convertThaiDateToISO(String thaiDate) {
        try {
            DateTimeFormatter thaiFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH);
            DateTimeFormatter isoFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

            String[] parts = thaiDate.split("/");
            if (parts.length == 3) {
                int buddhistYear = Integer.parseInt(parts[2]) - 543;
                String convertedDate = String.format("%s/%s/%d", parts[0], parts[1], buddhistYear);
                LocalDate date = LocalDate.parse(convertedDate, thaiFormatter);
                return date.format(isoFormatter);
            }
        } catch (Exception e) {
            Logger logger = createLogger(Utility.class);
            logger.warning("❌ Error converting date: " + thaiDate + "; " + e.getMessage());
            return "";
        }
        return "";
    }
}