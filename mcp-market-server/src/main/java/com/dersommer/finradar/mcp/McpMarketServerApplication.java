package com.dersommer.finradar.mcp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class McpMarketServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(McpMarketServerApplication.class, args);
    }
}
