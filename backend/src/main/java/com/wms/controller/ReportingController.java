package com.wms.controller;

import com.wms.dto.inventory.InventoryTransactionDto;
import com.wms.dto.inventory.OnhandDto;
import com.wms.reporting.OnhandSummaryDto;
import com.wms.reporting.ReportingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportingController {

    private final ReportingService reportingService;

    @GetMapping("/onhand")
    public List<OnhandDto> onhand() {
        return reportingService.listOnhand();
    }

    @GetMapping("/onhand/summary")
    public List<OnhandSummaryDto> onhandSummary() {
        return reportingService.onhandSummary();
    }

    @GetMapping("/items/{itemId}/transactions")
    public List<InventoryTransactionDto> transactions(@PathVariable Long itemId) {
        return reportingService.transactionHistory(itemId);
    }
}
