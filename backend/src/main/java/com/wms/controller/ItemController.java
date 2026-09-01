package com.wms.controller;

import com.wms.dto.common.ItemDto;
import com.wms.dto.inventory.ItemScanResponse;
import com.wms.service.ItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/items")
@RequiredArgsConstructor
public class ItemController {

    private final ItemService itemService;

    @GetMapping
    public List<ItemDto> list() {
        return itemService.listAll();
    }

    @GetMapping("/search")
    public List<ItemDto> search(@RequestParam(required = false) String keyword,
                                 @RequestParam(required = false) String category) {
        return itemService.search(keyword, category);
    }

    @GetMapping("/by-barcode/{barcode}")
    public ItemDto byBarcode(@PathVariable String barcode) {
        return itemService.findByBarcode(barcode);
    }

    /** The mobile scanner's primary call: scan -> item + on-hand + locator(s). */
    @GetMapping("/scan/{barcode}")
    public ItemScanResponse scan(@PathVariable String barcode) {
        return itemService.scanByBarcode(barcode);
    }
}
