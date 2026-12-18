package com.hospitalmanagement.discharge.controller;

import com.hospitalmanagement.discharge.dto.DischargeRecordRequest;
import com.hospitalmanagement.discharge.dto.DischargeRecordResponse;
import com.hospitalmanagement.discharge.service.DischargeRecordService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/platform/discharges")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class PlatformDischargeController {

    private final DischargeRecordService dischargeRecordService;

    public PlatformDischargeController(DischargeRecordService dischargeRecordService) {
        this.dischargeRecordService = dischargeRecordService;
    }

    @GetMapping
    public List<DischargeRecordResponse> list() {
        return dischargeRecordService.list(100, 0);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DischargeRecordResponse create(
            @Valid @RequestBody DischargeRecordRequest request
    ) {
        return dischargeRecordService.create(request);
    }

    @PutMapping("/{ipid}")
    public DischargeRecordResponse update(
            @PathVariable String ipid,
            @Valid @RequestBody DischargeRecordRequest request
    ) {
        return dischargeRecordService.update(ipid, request);
    }
}
