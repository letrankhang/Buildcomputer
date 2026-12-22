package com.buildpc.promotion.controller;

import com.buildpc.promotion.dto.CurrentPromotions;
import com.buildpc.promotion.service.CurrentPromotionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/promotions")
@RequiredArgsConstructor
public class PromotionController {

    private final CurrentPromotionService promotions;

    @GetMapping
    public CurrentPromotions now() {
        return promotions.now();
    }
}
