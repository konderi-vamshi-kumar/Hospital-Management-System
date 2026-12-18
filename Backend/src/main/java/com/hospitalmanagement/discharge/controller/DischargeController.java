package com.hospitalmanagement.discharge.controller;

import com.hospitalmanagement.discharge.dto.DischargeRecordResponse;
import com.hospitalmanagement.discharge.service.DischargeRecordService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/discharges")
public class DischargeController {

    private final DischargeRecordService dischargeRecordService;

    public DischargeController(DischargeRecordService dischargeRecordService) {
        this.dischargeRecordService = dischargeRecordService;
    }

    @GetMapping
    public List<DischargeRecordResponse> list(
            @RequestParam(defaultValue = "25") int limit,
            @RequestParam(defaultValue = "0") int offset
    ) {
        return dischargeRecordService.list(limit, offset);
    }

    @GetMapping("/{ipid}")
    public DischargeRecordResponse get(@PathVariable String ipid) {
        return dischargeRecordService.get(ipid);
    }
}
