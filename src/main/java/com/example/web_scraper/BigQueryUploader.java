package com.example.web_scraper;

import com.google.cloud.bigquery.InsertAllResponse;
import com.google.cloud.bigquery.InsertAllRequest;
import com.google.cloud.bigquery.BigQueryOptions;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.bigquery.BigQueryError;
import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.TableId;
import java.util.logging.Logger;
import java.io.FileInputStream;
import java.util.Collection;
import java.util.ArrayList;
import java.util.HashMap;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public class BigQueryUploader {

    private BigQuery bigquery;
    private String datasetName;
    private String tableName;
    private GoogleCredentials credentials;
    private String credentialsPath = EnvLoader.get("GOOGLE_APPLICATION_CREDENTIALS");
    private static final Logger logger = Utility.createLogger(BigQueryUploader.class);

    public BigQueryUploader(String datasetName, String tableName) {
        try {
            this.credentials = GoogleCredentials.fromStream(new FileInputStream(credentialsPath));
        } catch (Exception e) {
            logger.severe("❌ Error loading credentials: " + e.getMessage());
        }
        this.bigquery = BigQueryOptions.newBuilder().setCredentials(credentials).build().getService();
        this.datasetName = datasetName;
        this.tableName = tableName;
    }

    public void uploadData(Collection<DataRecord> dataCollection) {
        TableId tableId = TableId.of(datasetName, tableName);
        List<InsertAllRequest.RowToInsert> rows = new ArrayList<>();
        String currentTimestamp = Instant.now().toString();

        for (DataRecord record : dataCollection) {
            Map<String, Object> rowContent = new HashMap<>();
            rowContent.put("uid", record.getUid());
            rowContent.put("department", record.getDepartment());
            rowContent.put("title", record.getTitle());
            rowContent.put("announcementDate", record.getAnnouncementDate());
            rowContent.put("announcementExpire", record.getAnnouncementExpire());
            rowContent.put("budget", record.getBudget());
            rowContent.put("status", record.getStatus());
            rowContent.put("import_date", currentTimestamp);
            rows.add(InsertAllRequest.RowToInsert.of(rowContent));
        }
        InsertAllResponse response = bigquery.insertAll(
                InsertAllRequest.newBuilder(tableId)
                        .setRows(rows)
                        .build());
        if (response.hasErrors()) {
            for (Map.Entry<Long, List<BigQueryError>> entry : response.getInsertErrors().entrySet()) {
                logger.severe("❌ Error inserting row " + entry.getKey() + ": " + entry.getValue());
            }
        } else {
            logger.info("✅ Data uploaded successfully!");
        }
    }
}