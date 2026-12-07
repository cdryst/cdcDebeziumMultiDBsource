package com.apparel.cdc;


import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CdcPostgresApplication {

    static {
        // Load .env file before Spring Boot starts
        // This allows environment variables from .env to be available to Spring Boot
        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMissing()  // Don't fail if .env file doesn't exist
                .load();
        
        // Set system properties from .env file so Spring Boot can use them
        dotenv.entries().forEach(entry -> {
            String key = entry.getKey();
            String value = entry.getValue();
            if (System.getProperty(key) == null && System.getenv(key) == null) {
                // Only set if not already set as system property or environment variable
                System.setProperty(key, value);
            }
        });
    }

    public static void main(final String[] args) {
        SpringApplication.run(CdcPostgresApplication.class, args);
    }
}
