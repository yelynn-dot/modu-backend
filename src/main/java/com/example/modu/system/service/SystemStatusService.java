package com.example.modu.system.service;

import com.example.modu.system.dto.SystemStatusResponse;
import org.springframework.stereotype.Service;

@Service
public class SystemStatusService {
    public SystemStatusResponse status() {
        return new SystemStatusResponse("UP");
    }
}
