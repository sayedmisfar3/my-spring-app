package com.clinic; // Make sure this matches your project's actual package structure

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;
import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

@Component
public class BrowserOpener implements ApplicationListener<ApplicationReadyEvent> {

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        // This method triggers EXACTLY when the system is 100% up and running
        String url = "https://localhost:9091/";
        
        // Ensure headless mode is disabled so Java can interact with your computer screen
        System.setProperty("java.awt.headless", "false");

        if (Desktop.isDesktopSupported()) {
            Desktop desktop = Desktop.getDesktop();
            try {
                // Instantly opens your default system browser to your landing page
                desktop.browse(new URI(url));
            } catch (IOException | URISyntaxException e) {
                System.err.println("Failed to launch automatic system window browser gateway: " + e.getMessage());
            }
        } else {
            // Fallback for operating systems that try to block automated desktop tasks
            Runtime runtime = Runtime.getRuntime();
            try {
                String os = System.getProperty("os.name").toLowerCase();
                if (os.contains("win")) {
                    runtime.exec("roundll32 url.dll,FileProtocolHandler " + url);
                } else if (os.contains("mac")) {
                    runtime.exec("open " + url);
                } else if (os.contains("nix") || os.contains("nux")) {
                    runtime.exec("xdg-open " + url);
                }
            } catch (IOException e) {
                System.err.println("Automated fallback browser launch cycle crashed: " + e.getMessage());
            }
        }
    }
}