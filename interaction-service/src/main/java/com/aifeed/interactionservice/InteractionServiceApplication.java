package com.aifeed.interactionservice;

import com.aifeed.common.ServiceStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
public class InteractionServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(InteractionServiceApplication.class, args);
    }
}

@RestController
class StatusController {
    @GetMapping("/status")
    ServiceStatus status(@Value("${spring.application.name}") String name) {
        return new ServiceStatus(name, "UP");
    }
}
