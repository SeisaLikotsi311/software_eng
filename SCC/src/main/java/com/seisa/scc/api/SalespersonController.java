package com.seisa.scc.api;

import com.seisa.scc.domain.Salesperson;
import com.seisa.scc.entry.NewSalesperson;
import com.seisa.scc.entry.SalespersonService;
import com.seisa.scc.persistence.SalespersonDirectory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Lists and adds salespeople for the frontend. */
@RestController
@RequestMapping("/api/salespeople")
class SalespersonController {
    private final SalespersonDirectory directory;
    private final SalespersonService salespeople;

    /**
     * @param directory lists the salespeople
     * @param salespeople checks and stores a new one
     */
    SalespersonController(SalespersonDirectory directory, SalespersonService salespeople) {
        this.directory = directory;
        this.salespeople = salespeople;
    }

    /** Handles {@code GET /api/salespeople}: every salesperson, ordered by name. */
    @GetMapping
    List<Salesperson> all() {
        return directory.findAll();
    }

    /**
     * Handles {@code POST /api/salespeople}.
     *
     * @return the stored salesperson with their new id, with status 201 Created
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Salesperson add(@RequestBody NewSalesperson entered) {
        return salespeople.add(entered);
    }
}
