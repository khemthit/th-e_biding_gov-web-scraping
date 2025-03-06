package com.example.web_scraper;

import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import static com.example.web_scraper.Utility.*;
import org.openqa.selenium.support.ui.Select;
import java.nio.charset.StandardCharsets;
import java.awt.image.BufferedImage;
import java.util.logging.*;
import javax.imageio.ImageIO;
import org.openqa.selenium.*;
import java.io.IOException;
import java.util.ArrayList;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.json.JSONObject;
import org.json.JSONArray;
import java.time.Duration;
import java.util.List;
import java.io.File;

public class Scraper {
    private static final String webUrl = "http://www.gprocurement.go.th/new_index.html";
    private static final String settingFileName = "./setting.json";
    private static final String resultFileName = "./data_collection.csv";
    private static final String captChaFileName = "./captcha.png";
    private static final String datasetName = "temp";
    private static final String tableName = "web_ebiding";
    private static final BigQueryUploader uploader = new BigQueryUploader(datasetName, tableName);
    private static final CsvExporter csvExporter = new CsvExporter(resultFileName);
    private static final Logger logger = createLogger(Scraper.class);

    private WebDriver driver;
    private WebDriverWait wait;

    public Scraper(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;

        // Handle CAPTCHA
        int attempts = 0;
        boolean success = false;

        while (attempts <= 10 && !success) {
            try {
                // Wait for CAPTCHA iframe & switch
                wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt("iframePop"));
                wait.until(ExpectedConditions.elementToBeClickable(By.id("BtnRef"))).click();

                // Check if CAPTCHA is present
                if (!driver.findElements(By.id("captcha_image")).isEmpty()) {
                    // Get CAPTCHA element
                    WebElement captchaElement = wait
                            .until(ExpectedConditions.presenceOfElementLocated(By.id("captcha_image")));

                    // Capture screenshot of CAPTCHA only
                    File captchaScreenshot = captchaElement.getScreenshotAs(OutputType.FILE);
                    BufferedImage captchaImg = ImageIO.read(captchaScreenshot);

                    // Save CAPTCHA image
                    ImageIO.write(captchaImg, "png", new File(captChaFileName));

                    // Verify CAPTCHA
                    String captchaText = CaptchaVerifier.verify(captchaImg); // Insert CAPTCHA

                    if (captchaText == null || captchaText.isEmpty()) {
                        logger.warning("⚠️ CAPTCHA recognition failed, retrying...");
                        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//input[@id='BtnRef']")))
                                .click();
                        attempts++;
                        continue;
                    }

                    // Enter CAPTCHA text
                    driver.findElement(By.id("CAPTCHA")).clear();
                    driver.findElement(By.id("CAPTCHA")).sendKeys(captchaText);
                    wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//input[@id='confirm']"))).click();

                    // Check if CAPTCHA is incorrect
                    driver.switchTo().defaultContent();
                    if (driver.findElements(By.xpath("/html/body/div[contains(@class, 'ui-dialog')]")).isEmpty()) {
                        success = true;
                        logger.info("✅ CAPTCHA passed!");
                    } else {
                        logger.warning("❌ CAPTCHA incorrect, retrying...");
                        attempts++;
                    }
                }
            } catch (Exception e) {
                logger.severe("❌ Error processing CAPTCHA: " + e.getMessage());
                try {
                    Thread.sleep(60000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
                attempts++;
            }
        }

        if (!success) {
            logger.severe("🚨 Failed to pass CAPTCHA after 10 attempts.");
            System.exit(1);
        }
        // Wait for the page to load
        try {
            Thread.sleep(10000);
        } catch (InterruptedException e) {
            logger.severe("❌ Interrupted: " + e.getMessage());
        }
        // Check if there's a "No results" message
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//*[@id=\"form1\"]/table[1]/tbody/tr/td/table[3]")));
        String messageText = driver
                .findElement(By.xpath("//*[@id='form1']/table[1]/tbody/tr/td/table[3]/tbody/tr[2]/td")).getText()
                .trim();

        if (!messageText.contains("ข้อความปฎิเสธ")) {
            // Start scraping data
            try {
                boolean hasNextPage = true;
                Integer counter = 0;
                while (hasNextPage) {
                    List<DataRecord> dataCollection = new ArrayList<>();
                    wait.until(ExpectedConditions
                            .presenceOfElementLocated(
                                    By.xpath("//*[@id=\"form1\"]/table[1]/tbody/tr/td/table[3]")));
                    List<WebElement> rows = driver.findElements(
                            By.xpath("//*[@id='form1']/table[1]/tbody/tr/td/table[3]/tbody/tr[position()>1]"));
                    if (rows == null || rows.isEmpty()) {
                        hasNextPage = false;
                        logger.warning("❌ No data found.");
                        break;
                    }
                    for (WebElement row : rows) {
                        try {
                            String uid = row.findElement(By.xpath(".//td[7]/a")).getAttribute("onclick")
                                    .split("'")[1];
                            String department = row.findElement(By.xpath(".//td[2]")).getAttribute("textContent")
                                    .trim();
                            String title = row.findElement(By.xpath(".//td[3]")).getAttribute("textContent").trim();
                            String dateText = row.findElement(By.xpath(".//td[4]")).getAttribute("textContent")
                                    .replace("\u00a0", "").trim();
                            String[] dates = dateText.split("-");
                            String announcementDate = dates.length > 0 ? convertThaiDateToISO(dates[0].trim()) : "";
                            String announcementExpire = dates.length > 1 ? convertThaiDateToISO(dates[1].trim())
                                    : "";
                            String budgetText = row.findElement(By.xpath(".//td[5]")).getAttribute("textContent")
                                    .trim();
                            budgetText = budgetText.replace(",", "").replace("\u00a0", "").trim();
                            double budget = Double.parseDouble(budgetText);
                            String status = row.findElement(By.xpath(".//td[6]")).getAttribute("textContent")
                                    .trim();
                            // DataRecord object
                            DataRecord record = new DataRecord(uid, department, title, announcementDate,
                                    announcementExpire, budget, status);
                            dataCollection.add(record);
                        } catch (Exception e) {
                            logger.warning("❌ Failed to extract row; " + e.getMessage());
                            continue;
                        }
                    }
                    csvExporter.exportData(dataCollection);
                    uploader.uploadData(dataCollection);
                    try {
                        WebElement paginationContainer = wait.until(ExpectedConditions
                                .presenceOfElementLocated(By.xpath("//*[@id='tableb3']/tbody/tr")));

                        List<WebElement> nextButtons = paginationContainer.findElements(
                                By.xpath(".//td[contains(@onclick, 'pageNext') or contains(@onclick, 'next')]"));

                        // Check if we have a "next" button and if it's clickable
                        if (!nextButtons.isEmpty() && nextButtons.get(0).isEnabled()
                                && !nextButtons.get(0).getAttribute("class").contains("disabled")) {
                            hasNextPage = true;
                            nextButtons.get(0).click();
                            logger.info("✅ Moving to the next page..." + (counter + 1));
                        } else {
                            hasNextPage = false;
                            logger.info("⚠️ No more pages found!");
                        }
                    } catch (Exception e) {
                        logger.warning("⚠️ Error finding next page button");
                        hasNextPage = false;
                    }
                    Thread.sleep(10000);
                    counter++;
                }
                logger.info("✅ Collected data successfully from " + counter + " pages!");
            } catch (IOException e) {
                logger.severe("❌ Error processing data: " + e.getMessage());
            } catch (InterruptedException e) {
                logger.severe("❌ Interrupted: " + e.getMessage());
            }
        } else {
            logger.info("⚠️ No search results found for this query.");
        }
    }

    public static void main(String[] args) throws InterruptedException {
        FirefoxOptions options = new FirefoxOptions();
        options.setCapability("webSocketUrl", true);
        options.setAcceptInsecureCerts(true);
        options.setUnhandledPromptBehaviour(UnexpectedAlertBehaviour.ACCEPT);

        // Set up WebDriver
        WebDriver driver = new FirefoxDriver(options);
        driver.manage().window().maximize();
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(30));

        try {
            // Browser
            driver.get(webUrl);

            // Handle popup
            try {
                if (!driver.findElements(By.xpath("//div[contains(@class, 'modal-dialog')]")).isEmpty()) {
                    wait.until(ExpectedConditions.elementToBeClickable(By.id("home-popup-close-button"))).click();
                }
            } catch (Exception e) {
                logger.warning("⚠️ Warning: Error while handling popup");
            }

            // Select ประกาศร่าง TOR
            WebElement dropdownElement = wait.until(ExpectedConditions.elementToBeClickable(By.id("annoucnetype")));
            new Select(dropdownElement).selectByValue("1");
            wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//a[@class='btn-wh ff']"))).click();
            dropdownElement = wait.until(ExpectedConditions.elementToBeClickable(By.id("announceType")));
            new Select(dropdownElement).selectByValue("1");

            // First, let's add code to read keywords from setting.json
            try {
                // Read keywords from setting.json
                String settingJson = new String(Files.readAllBytes(Paths.get(settingFileName)), StandardCharsets.UTF_8);
                JSONObject settingsObj = new JSONObject(settingJson);
                JSONArray keywordsArray = settingsObj.getJSONArray("keywords");

                if (keywordsArray != null && keywordsArray.length() > 0) {
                    logger.info("📋 Found " + keywordsArray.length() + " keywords in settings.json");

                    for (int i = 0; i < keywordsArray.length(); i++) {
                        logger.info("🔍 Searching with keywords: " + keywordsArray.getString(i));
                        if (keywordsArray.getString(i).length() >= 4) {
                            // Enter the search query
                            // Find the search box element
                            WebElement searchBox = wait.until(ExpectedConditions.presenceOfElementLocated(
                                    By.xpath("//input[@id='projectName']")));
                            searchBox.clear();
                            searchBox.sendKeys(keywordsArray.getString(i));
                            // Click search
                            wait.until(ExpectedConditions
                                    .elementToBeClickable(By.xpath("//input[@onclick='clkSearch();']"))).click();
                            // Create Scraper instance and start scraping
                            new Scraper(driver, wait);
                        } else {
                            logger.info("⚠️ Keyword is too short, skipping...");
                            continue;
                        }
                    }
                    logger.info("✅ Search completed successfully!");
                } else {
                    logger.info("⚠️ No keywords found in settings.json, proceeding without keyword search");
                }
            } catch (IOException e) {
                logger.severe("❌ Error reading settings.json: " + e.getMessage());
                logger.info("⚠️ Proceeding without keyword search");
            } catch (Exception e) {
                logger.severe("❌ Error applying keyword search: " + e.getMessage());
                logger.info("⚠️ Proceeding without keyword search");
            }
        } finally {
            // Close the browser
            logger.info("✅ Closing the browser...");
            driver.quit();
        }
    }
}