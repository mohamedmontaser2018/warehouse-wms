package com.wms.controller;

import com.wms.dto.pick.CreatePickOrderRequest;
import com.wms.dto.pick.PickOrderResponse;
import com.wms.service.PickOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/pick-orders")
@RequiredArgsConstructor
public class PickOrderController {

    private final PickOrderService pickOrderService;

    @PostMapping
    public PickOrderResponse create(@Valid @RequestBody CreatePickOrderRequest request, Authentication authentication) {
        return pickOrderService.createPickOrder(request, authentication.getName());
    }

    @PostMapping("/lines/{lineId}/allocate")
    public void allocate(@PathVariable Long lineId) {
        pickOrderService.allocateLine(lineId);
    }

    @PostMapping("/{id}/confirm-pick")
    public PickOrderResponse confirmPick(@PathVariable Long id) {
        return pickOrderService.confirmPick(id);
    }

    @GetMapping("/{id}")
    public PickOrderResponse get(@PathVariable Long id) {
        return pickOrderService.getPickOrder(id);
    }

    @GetMapping
    public List<PickOrderResponse> list() {
        return pickOrderService.listAll();
    }
}
