package com.wms.controller;

import com.wms.dto.transfer.CreateTransferOrderRequest;
import com.wms.dto.transfer.TransferOrderResponse;
import com.wms.service.TransferOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transfer-orders")
@RequiredArgsConstructor
public class TransferOrderController {

    private final TransferOrderService transferOrderService;

    @PostMapping
    public TransferOrderResponse create(@Valid @RequestBody CreateTransferOrderRequest request, Authentication authentication) {
        return transferOrderService.createAndExecute(request, authentication.getName());
    }

    @GetMapping("/{id}")
    public TransferOrderResponse get(@PathVariable Long id) {
        return transferOrderService.getTransferOrder(id);
    }
}
