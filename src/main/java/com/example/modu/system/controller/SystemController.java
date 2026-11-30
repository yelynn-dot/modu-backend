package com.example.modu.system.controller;

import com.example.modu.common.api.ApiResponse;
import com.example.modu.system.dto.SystemStatusResponse;
import com.example.modu.system.service.SystemStatusService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
public class SystemController {
    private final SystemStatusService service;

    public SystemController(SystemStatusService service) {
        this.service = service;
    }

    @GetMapping("/status")
    public ApiResponse<SystemStatusResponse> status() {
        return ApiResponse.of(service.status());
    }
}
