package com.buildpc.builder.controller;

import java.util.List;

import com.buildpc.builder.dto.BuildCheck;
import com.buildpc.builder.dto.BuildItem;
import com.buildpc.builder.dto.BuildRequest;
import com.buildpc.builder.dto.PartOption;
import com.buildpc.builder.dto.Slot;
import com.buildpc.builder.service.BuilderService;
import com.buildpc.common.web.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/builder")
@RequiredArgsConstructor
public class BuilderController {

    private final BuilderService builder;

    @PostMapping("/check")
    public BuildCheck check(@Valid @RequestBody BuildRequest request) {
        return builder.check(request.items());
    }

    @GetMapping("/parts")
    public PageResponse<PartOption> parts(@RequestParam Slot slot,
            @RequestParam(required = false) @Size(max = 20)
            List<@Pattern(regexp = "[A-Z]{1,16}:[0-9]{1,18}:[1-8]") String> selected,
            @RequestParam(defaultValue = "") @Size(max = 100) String q,
            @RequestParam(defaultValue = "false") boolean all,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        var items = selected == null ? List.<BuildItem>of() : selected.stream().map(BuildItem::parse).toList();
        return builder.options(slot, items, q, all, page, size);
    }
}
