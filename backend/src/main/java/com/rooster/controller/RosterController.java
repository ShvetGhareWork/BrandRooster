package com.rooster.controller;

import com.rooster.dto.RosterDtos.*;
import com.rooster.service.RosterService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class RosterController {

    private final RosterService rosterService;

    public RosterController(RosterService rosterService) {
        this.rosterService = rosterService;
    }

    @PostMapping("/rosters/generate")
    public RosterSummaryDto generate(@Valid @RequestBody GenerateRosterRequest req) {
        return rosterService.generateRoster(req.year(), req.month());
    }

    @GetMapping("/rosters/by-period")
    public RosterSummaryDto getByPeriod(@RequestParam int year, @RequestParam int month) {
        return rosterService.findByYearMonth(year, month);
    }

    @GetMapping("/rosters/{id}")
    public RosterDetailDto getRoster(
            @PathVariable Long id,
            @RequestParam(required = false) Long pod,
            @RequestParam(required = false) Long brand,
            @RequestParam(required = false) Long process,
            @RequestParam(required = false) Long employee
    ) {
        return rosterService.getRosterDetail(id, pod, brand, process, employee);
    }

    @GetMapping("/rosters/{id}/coverage")
    public List<ProcessCoverageDayDto> getCoverage(
            @PathVariable Long id,
            @RequestParam(required = false) Long brand,
            @RequestParam(required = false) Long process
    ) {
        return rosterService.getCoverage(id, brand, process);
    }

    @GetMapping("/rosters/{id}/conflicts")
    public List<ConflictDto> getConflicts(@PathVariable Long id) {
        return rosterService.getConflicts(id);
    }

    @PostMapping("/rosters/{id}/entries/preview")
    public EditEntryPreviewDto previewEditEntry(
            @PathVariable Long id,
            @Valid @RequestBody EditEntryRequest req
    ) {
        return rosterService.previewEditEntry(id, req);
    }

    @PutMapping("/rosters/{id}/entries")
    public List<ConflictDto> editEntry(
            @PathVariable Long id,
            @Valid @RequestBody EditEntryRequest req
    ) {
        return rosterService.editEntry(id, req);
    }

    @PostMapping("/rosters/{id}/changes/preview")
    public ChangePreviewDto previewChange(
            @PathVariable Long id,
            @Valid @RequestBody ChangeRequest req
    ) {
        return rosterService.previewChange(id, req);
    }

    @PostMapping("/rosters/{id}/changes/apply")
    public List<ConflictDto> applyChange(
            @PathVariable Long id,
            @Valid @RequestBody ChangeRequest req
    ) {
        return rosterService.applyChange(id, req);
    }

    @GetMapping("/rosters/{id}/changes/log")
    public List<ChangeLogDto> getChangeLog(@PathVariable Long id) {
        return rosterService.getChangeLogs(id);
    }

    @PostMapping("/rosters/{id}/publish")
    public RosterSummaryDto publish(
            @PathVariable Long id,
            @RequestBody(required = false) PublishRequest req
    ) {
        return rosterService.publishRoster(id, req != null ? req.overrideReason() : null);
    }

    @GetMapping(value = "/rosters/{id}/export.csv", produces = "text/csv")
    public ResponseEntity<String> exportCsv(@PathVariable Long id) {
        String csv = rosterService.exportCsv(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=roster-" + id + ".csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/dashboard")
    public DashboardDto getDashboard(
            @RequestParam(defaultValue = "2026") int year,
            @RequestParam(defaultValue = "12") int month
    ) {
        return rosterService.getDashboard(year, month);
    }
}
