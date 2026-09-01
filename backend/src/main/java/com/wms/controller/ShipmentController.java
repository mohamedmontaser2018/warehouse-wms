package com.wms.controller;

import com.wms.dto.shipment.ShipmentResponse;
import com.wms.service.ShipmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ShipmentController {

    private final ShipmentService shipmentService;

    @PostMapping("/pick-orders/{id}/ship")
    public ShipmentResponse ship(@PathVariable Long id, Authentication authentication) {
        return shipmentService.shipPickOrder(id, authentication.getName());
    }

    @GetMapping("/shipments/{id}")
    public ShipmentResponse get(@PathVariable Long id) {
        return shipmentService.getShipment(id);
    }

    @GetMapping("/shipments")
    public List<ShipmentResponse> list() {
        return shipmentService.listAll();
    }
}
