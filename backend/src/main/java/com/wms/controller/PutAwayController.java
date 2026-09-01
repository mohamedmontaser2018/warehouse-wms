package com.wms.controller;

import com.wms.dto.putaway.PutAwayRequest;
import com.wms.dto.putaway.PutAwayResponse;
import com.wms.service.PutAwayService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/putaway")
@RequiredArgsConstructor
public class PutAwayController {

    private final PutAwayService putAwayService;

    /** The mobile put-away screen's submit action: two scans (item, locator) plus a quantity. */
    @PostMapping
    public PutAwayResponse putAway(@Valid @RequestBody PutAwayRequest request) {
        return putAwayService.putAway(request);
    }
}
