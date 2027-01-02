package com.seisa.scc.api;

import com.seisa.scc.domain.Deal;
import com.seisa.scc.entry.DealService;
import com.seisa.scc.entry.NewDeal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Adds deals for the frontend. */
@RestController
@RequestMapping("/api/deals")
class DealController {
    private final DealService deals;

    /**
     * @param deals checks and stores a new deal
     */
    DealController(DealService deals) {
        this.deals = deals;
    }

    /**
     * Handles {@code POST /api/deals}.
     *
     * @return the stored deal with its new id, with status 201 Created
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Deal add(@RequestBody NewDeal entered) {
        return deals.add(entered);
    }
}
