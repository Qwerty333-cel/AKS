package ru.campus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.jms.annotation.EnableJms;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.config.annotation.ContentNegotiationConfigurer;
import org.springframework.http.MediaType;

@SpringBootApplication
@EnableScheduling
@EnableJms
public class CampusApplication {
    public static void main(String[] args) {
        SpringApplication.run(CampusApplication.class, args);
    }

    @Bean
    WebMvcConfigurer defaults() {
        return new WebMvcConfigurer() {
            @Override public void configureContentNegotiation(ContentNegotiationConfigurer c) {
                c.defaultContentType(MediaType.APPLICATION_JSON);
            }
        };
    }
}
