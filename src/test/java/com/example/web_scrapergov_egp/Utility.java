package com.example.web_scrapergov_egp;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class Utility {
    public static String convertThaiDateToISO(String thaiDate) {
        try {
            DateTimeFormatter thaiFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH);
            DateTimeFormatter isoFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

            String[] parts = thaiDate.split("/");
            if (parts.length == 3) {
                int buddhistYear = Integer.parseInt(parts[2]);
                int gregorianYear = buddhistYear - 543;
                thaiDate = parts[0] + "/" + parts[1] + "/" + gregorianYear;
            }

            LocalDate date = LocalDate.parse(thaiDate, thaiFormatter);
            return date.format(isoFormatter);
        } catch (Exception e) {
            System.err.println("❌ Error converting date: " + thaiDate);
            return "";
        }
    }
}
