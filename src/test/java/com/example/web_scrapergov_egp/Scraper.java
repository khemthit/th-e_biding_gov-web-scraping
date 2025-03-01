package com.example.web_scrapergov_egp;

import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.support.ui.Select;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import com.opencsv.CSVWriter;
import org.openqa.selenium.*;
import java.io.IOException;
import java.util.ArrayList;
import java.io.FileWriter;
import java.time.Duration;
import java.util.Scanner;
import java.util.List;
import java.io.File;

import static com.example.web_scrapergov_egp.Utility.convertThaiDateToISO;

public class Scraper {
    private static final String resultFileName = "./data_collection.csv";
    private static final String captChaFileName = "./captcha.png";
    private static final String datasetName = "temp";
    private static final String tableName = "web_ebiding";
    private static final BigQueryUploader uploader = new BigQueryUploader(datasetName, tableName);

    public static void main(String[] args) throws InterruptedException {
        FirefoxOptions options = new FirefoxOptions();
        options.setCapability("webSocketUrl", true);
        options.setAcceptInsecureCerts(true);
        options.setUnhandledPromptBehaviour(UnexpectedAlertBehaviour.ACCEPT);

        // Set up WebDriver
        WebDriver driver = new FirefoxDriver(options);
        driver.manage().window().maximize();
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));

        try {
            // Browser
            driver.get("http://www.gprocurement.go.th/new_index.html");

            // Handle popup
            try{
                if (!driver.findElements(By.xpath("//div[contains(@class, 'modal-dialog')]")).isEmpty()) {
                wait.until(ExpectedConditions.elementToBeClickable(By.id("home-popup-close-button"))).click();
            }
            } catch (Exception e) {
                System.err.println("⚠️ Warning: Error while handling popup");
            }

            // Select ประกาศร่าง TOR
            WebElement dropdownElement = wait.until(ExpectedConditions.elementToBeClickable(By.id("annoucnetype")));
            new Select(dropdownElement).selectByValue("1");
            wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//a[@class='btn-wh ff']"))).click();
            dropdownElement = wait.until(ExpectedConditions.elementToBeClickable(By.id("announceType")));
            new Select(dropdownElement).selectByValue("1");
            wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//input[@onclick='clkSearch();']"))).click();

            int attempts = 0;
            boolean success = false;

            while (attempts <= 7 && !success) {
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
                            System.err.println("⚠️ CAPTCHA recognition failed, retrying...");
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
                            System.out.println("✅ CAPTCHA passed!");
                        } else {
                            System.err.println("❌ CAPTCHA incorrect, retrying...");
                            attempts++;
                        }
                    }
                } catch (Exception e) {
                    System.err.println("❌ Error processing CAPTCHA: " + e.getMessage());
                    Thread.sleep(5000);
                    attempts++;
                }
            }
            if (!success) {
                System.err.println("🚨 Failed to pass CAPTCHA after 7 attempts.");
                System.exit(1);
            }
            try (CSVWriter csvWriter = new CSVWriter(new FileWriter(resultFileName, true))) {
                boolean hasNextPage = true;
                while (hasNextPage) {
                    List<DataRecord> dataCollection = new ArrayList<>();
                    wait.until(ExpectedConditions
                            .presenceOfElementLocated(By.xpath("//*[@id=\"form1\"]/table[1]/tbody/tr/td/table[3]")));
                    List<WebElement> rows = driver.findElements(
                            By.xpath("//*[@id='form1']/table[1]/tbody/tr/td/table[3]/tbody/tr[position()>1]"));
                    if (rows == null || rows.isEmpty()) {
                        hasNextPage = false;
                        System.err.println("❌ No data found.");
                        break;
                    }
                    for (WebElement row : rows) {
                        try {
                            String uid = row.findElement(By.xpath(".//td[7]/a")).getAttribute("onclick").split("'")[1];
                            String department = row.findElement(By.xpath(".//td[2]")).getAttribute("textContent")
                                    .trim();
                            String title = row.findElement(By.xpath(".//td[3]")).getAttribute("textContent").trim();
                            String dateText = row.findElement(By.xpath(".//td[4]")).getAttribute("textContent")
                                    .replace("\u00a0", "").trim();
                            String[] dates = dateText.split("-");
                            String announcementDate = dates.length > 0 ? convertThaiDateToISO(dates[0].trim()) : "";
                            String announcementExpire = dates.length > 1 ? convertThaiDateToISO(dates[1].trim()) : "";
                            String budgetText = row.findElement(By.xpath(".//td[5]")).getAttribute("textContent")
                                    .trim();
                            budgetText = budgetText.replace(",", "").replace("\u00a0", "").trim(); // ลบ comma และ space
                            double budget = Double.parseDouble(budgetText);
                            String status = row.findElement(By.xpath(".//td[6]")).getAttribute("textContent").trim();
                            // DataRecord object
                            DataRecord record = new DataRecord(uid, department, title, announcementDate,
                                    announcementExpire, budget, status);
                            dataCollection.add(record);
                        } catch (Exception e) {
                            System.out.println("❌ Failed to extract row;" + e.getMessage());
                            continue;
                        }
                    }
                    uploader.uploadData(dataCollection);
                    List<WebElement> nextButtons = wait.until(ExpectedConditions.presenceOfAllElementsLocatedBy(
                            By.xpath("//*[@id='tableb3']/tbody/tr/td[8][contains(@onclick, 'pageNext')]")));
                    if (!nextButtons.isEmpty()) {
                        System.out.println("✅ Next page found!");
                        hasNextPage = true;
                        nextButtons.get(0).click();
                    } else {
                        hasNextPage = false;
                        System.out.println("⚠️ No more pages found!");
                    }
                }
                System.out.println("✅Collected data successfully!");
            } catch (IOException e) {
                System.err.println("❌ Error processing data: " + e.getMessage());
            }
            // Wait for search results
            System.out.println("Press Enter to exit...");
            Scanner scanner = new Scanner(System.in);
            scanner.nextLine();
        } finally {
            driver.quit();
        }
    }
}