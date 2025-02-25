package com.example.web_scrapergov_egp;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import org.openqa.selenium.Alert;
import java.time.Duration;
import java.util.Scanner;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;

public class Scraper {
    public static void main(String[] args) throws InterruptedException {
        FirefoxOptions options = new FirefoxOptions();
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
            if (driver.findElements(By.xpath("//div[contains(@class, 'modal-dialog')]")).size() > 0) {
                wait.until(ExpectedConditions.elementToBeClickable(By.id("home-popup-close-button"))).click();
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
                        WebElement captchaElement = wait.until(ExpectedConditions.presenceOfElementLocated(By.id("captcha_image")));

                        // Capture screenshot of CAPTCHA only
                        File captchaScreenshot = captchaElement.getScreenshotAs(OutputType.FILE);
                        BufferedImage captchaImg = ImageIO.read(captchaScreenshot);

                        // Save CAPTCHA image
                        ImageIO.write(captchaImg, "png", new File("captcha.png"));

                        // Verify CAPTCHA
                        String captchaText = CaptchaVerifier.verify(captchaImg); // Insert CAPTCHA

                        if (captchaText == null || captchaText.isEmpty()) {
                            System.err.println("⚠️ CAPTCHA recognition failed, retrying...");
                            wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//input[@id='BtnRef']"))).click();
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
                System.err.println("🚨 Failed to pass CAPTCHA after 5 attempts.");
                System.exit(1);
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