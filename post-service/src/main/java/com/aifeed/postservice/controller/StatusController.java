package com.aifeed.postservice.controller;

import com.aifeed.common.ServiceStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatusController {
    @GetMapping("/status")
    public ServiceStatus status(@Value("${spring.application.name}") String name) {
        return new ServiceStatus(name, "UP");
    }
}
