package com.devcollab.e2e.support;

import com.microsoft.playwright.Browser;

// Phone profiles, using the same values as Playwright's built-in device descriptors (which Java does not ship).
public enum Device {

    PIXEL5("chromium", 393, 727, 2.75,
            "Mozilla/5.0 (Linux; Android 11; Pixel 5) AppleWebKit/537.36 (KHTML, like Gecko) "
                    + "Chrome/120.0.0.0 Mobile Safari/537.36"),
    IPHONE12("webkit", 390, 664, 3,
            "Mozilla/5.0 (iPhone; CPU iPhone OS 14_4 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) "
                    + "Version/14.0.3 Mobile/15E148 Safari/604.1");

    public final String browser;
    private final int width;
    private final int height;
    private final double scale;
    private final String userAgent;

    Device(String browser, int width, int height, double scale, String userAgent) {
        this.browser = browser;
        this.width = width;
        this.height = height;
        this.scale = scale;
        this.userAgent = userAgent;
    }

    public Browser.NewContextOptions applyTo(Browser.NewContextOptions options) {
        return options
                .setViewportSize(width, height)
                .setDeviceScaleFactor(scale)
                .setIsMobile(true)
                .setHasTouch(true)
                .setUserAgent(userAgent);
    }

    public static Device fromName(String name) {
        return name.isBlank() ? null : valueOf(name.toUpperCase());
    }
}
