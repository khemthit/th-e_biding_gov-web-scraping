# Web Scraper for Thai Government Procurement Website

This project is a Java-based web scraper for the Thai Government Procurement website (`gprocurement.go.th`). The scraper collects data about procurement announcements, handles CAPTCHA verification, and exports the data to both CSV files and Google BigQuery.

## Features

- Automated browsing with Selenium WebDriver
- CAPTCHA verification using Google Gemini API
- Data collection from multiple pages
- Export to CSV format
- Upload to Google BigQuery database
- Keyword-based search functionality from settings file

## Prerequisites

- Java 23 or higher
- Maven
- Firefox browser installed
- Google Cloud Platform account (for BigQuery)

## Installation

1. Clone the repository:
   ```
   git clone https://github.com/oocaok/web_scraping-gov_e-gp.git
   ```

2. Navigate to the project directory:
   ```
   cd web-scraper
   ```

3. Create a `.env` file in the project root with the following variables:
   ```
   GOOGLE_APPLICATION_CREDENTIALS=path/to/your/credentials.json
   GEMINI_API_KEY=your_gemini_api_key
   GEMINI_API_URL=https://generativelanguage.googleapis.com/v1beta/models/gemini-pro-vision:generateContent
   PROMPT=What do you see? (Only output the extracted text in plain format & text without spacing)
   ```

4. Create a `setting.json` file with your search keywords:
   ```json
   {
     "keywords": ["keyword1", "keyword2", "keyword3"]
   }
   ```

5. Build the project with Maven:
   ```
   mvn clean package
   ```

## Usage

Run the scraper:
```
java -jar target/web_scraper-1.0-SNAPSHOT-jar-with-dependencies.jar
```

## Data Structure

The scraper collects the following data points:
- UID: Unique identifier for the announcement
- Department: Government department name
- Title: Announcement title
- Announcement Date: Start date of the announcement
- Announcement Expire: End date of the announcement
- Budget: Allocated budget for the project
- Status: Current status of the announcement

## Project Structure

- `Scraper.java`: Main scraping logic
- `CaptchaVerifier.java`: Handles CAPTCHA verification
- `BigQueryUploader.java`: Uploads data to Google BigQuery
- `CsvExporter.java`: Exports data to CSV files
- `DataRecord.java`: Data model class
- `EnvLoader.java`: Loads environment variables
- `Utility.java`: Utility functions

## Acknowledgements

- Thai Government Procurement Website
- Selenium WebDriver
- Google Cloud Platform

> Write Document [README.md](README.md) By Claude 3.7 Sonnet