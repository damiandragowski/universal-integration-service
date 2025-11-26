package com.fcp.universal.api;

import com.fcp.universal.api.model.SearchRequestDto;
import com.fcp.universal.api.model.SearchResponseDto;
import com.fcp.universal.service.SearchService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/search")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @PostMapping
    public SearchResponseDto search(@Valid @RequestBody SearchRequestDto request) {
        return searchService.search(request);
    }
}

