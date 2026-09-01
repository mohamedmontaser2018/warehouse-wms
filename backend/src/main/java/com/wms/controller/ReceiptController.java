package com.wms.controller;

import com.wms.dto.receiving.CreateReceiptRequest;
import com.wms.dto.receiving.ReceiptResponse;
import com.wms.service.ReceivingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/receipts")
@RequiredArgsConstructor
public class ReceiptController {

    private final ReceivingService receivingService;

    @PostMapping
    public ReceiptResponse create(@Valid @RequestBody CreateReceiptRequest request, Authentication authentication) {
        return receivingService.createReceipt(request, authentication.getName());
    }

    @GetMapping("/{id}")
    public ReceiptResponse get(@PathVariable Long id) {
        return receivingService.getReceipt(id);
    }

    @GetMapping
    public List<ReceiptResponse> listByWarehouse(@RequestParam Long warehouseId) {
        return receivingService.listByWarehouse(warehouseId);
    }
}
