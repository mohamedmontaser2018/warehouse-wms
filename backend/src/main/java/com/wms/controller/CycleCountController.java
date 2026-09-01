package com.wms.controller;

import com.wms.dto.cyclecount.CountEntryRequest;
import com.wms.dto.cyclecount.CreateCycleCountRequest;
import com.wms.dto.cyclecount.CycleCountResponse;
import com.wms.service.CycleCountService;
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
@RequestMapping("/api/cycle-counts")
@RequiredArgsConstructor
public class CycleCountController {

    private final CycleCountService cycleCountService;

    @PostMapping
    public CycleCountResponse create(@Valid @RequestBody CreateCycleCountRequest request, Authentication authentication) {
        return cycleCountService.createCycleCount(request, authentication.getName());
    }

    @PostMapping("/{id}/lines/{lineId}/count")
    public CycleCountResponse count(@PathVariable Long id, @PathVariable Long lineId,
                                     @Valid @RequestBody CountEntryRequest request) {
        return cycleCountService.enterCount(id, lineId, request);
    }

    @PostMapping("/{id}/post")
    public CycleCountResponse post(@PathVariable Long id, Authentication authentication) {
        return cycleCountService.postCycleCount(id, authentication.getName());
    }

    @GetMapping("/{id}")
    public CycleCountResponse get(@PathVariable Long id) {
        return cycleCountService.getCycleCount(id);
    }

    @GetMapping
    public List<CycleCountResponse> list() {
        return cycleCountService.listAll();
    }
}
