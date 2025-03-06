package com.example.web_scraper;

import com.opencsv.CSVWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

public class CsvExporter {
    private final String fileName;
    private static final String[] CSV_HEADER = {
            "UID", "Department", "Title", "Announcement Date",
            "Announcement Expire", "Budget", "Status"
    };

    public CsvExporter(String fileName) {
        this.fileName = fileName;
    }

    public void exportData(List<DataRecord> dataCollection) throws IOException {
        File file = new File(fileName);
        boolean fileExists = file.exists() && file.length() > 0;

        try (CSVWriter csvWriter = new CSVWriter(new FileWriter(fileName, true))) {
            // Write header only if file doesn't exist or is empty
            if (!fileExists) {
                csvWriter.writeNext(CSV_HEADER);
            }

            for (DataRecord record : dataCollection) {
                String[] csvLine = {
                        record.getUid(),
                        record.getDepartment(),
                        record.getTitle(),
                        record.getAnnouncementDate(),
                        record.getAnnouncementExpire(),
                        String.valueOf(record.getBudget()),
                        record.getStatus()
                };
                csvWriter.writeNext(csvLine);
            }
            csvWriter.flush();
            System.out.println("✅ Data exported to CSV successfully");
        } catch (IOException e) {
            System.err.println("❌ Error writing to CSV: " + e.getMessage());
            throw e;
        }
    }
}