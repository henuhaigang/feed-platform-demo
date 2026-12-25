package com.example.feed.aggregator.web;

import com.example.feed.aggregator.config.TraceIdFilter;
import com.example.feed.aggregator.model.FeedAggregateResponse;
import com.example.feed.aggregator.model.FeedQueryRequest;
import com.example.feed.aggregator.service.FeedAggregationService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

@RestController
@RequestMapping("/api/feed")
@Validated
public class FeedController {
    private final FeedAggregationService aggregationService;
    public FeedController(FeedAggregationService aggregationService) { this.aggregationService = aggregationService; }

    @PostMapping("/query")
    public ResponseEntity<FeedAggregateResponse> query(@Valid @RequestBody FeedQueryRequest request,
                                                        HttpServletRequest servletRequest) {
        String traceId = (String) servletRequest.getAttribute(TraceIdFilter.TRACE_ID_ATTRIBUTE);
        return ResponseEntity.ok(aggregationService.query(request, traceId));
    }
}
