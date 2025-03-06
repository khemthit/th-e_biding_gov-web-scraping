package com.example.web_scraper;

import static com.example.web_scraper.Utility.*;
import java.util.logging.Logger;
import com.opencsv.CSVWriter;
import java.io.IOException;
import java.io.FileWriter;
import java.util.List;
import java.io.File;

public class CsvExporter {
    private static final Logger logger = createLogger(CsvExporter.class);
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
            logger.info("✅ Data exported to CSV successfully");
        } catch (IOException e) {
            logger.severe("❌ Error writing to CSV: " + e.getMessage());
            throw e;
        }
    }
}