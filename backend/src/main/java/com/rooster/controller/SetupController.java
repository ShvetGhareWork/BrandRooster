package com.rooster.controller;

import com.rooster.dto.SetupDtos.*;
import com.rooster.service.SetupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class SetupController {

    private final SetupService setupService;

    public SetupController(SetupService setupService) {
        this.setupService = setupService;
    }

    // --- PODS ---
    @GetMapping("/pods")
    public List<PodDto> listPods() { return setupService.listPods(); }

    @PostMapping("/pods")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public PodDto createPod(@Valid @RequestBody PodRequest req) { return setupService.createPod(req); }

    @PutMapping("/pods/{id}")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    public PodDto updatePod(@PathVariable Long id, @Valid @RequestBody PodRequest req) { return setupService.updatePod(id, req); }

    @DeleteMapping("/pods/{id}")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePod(@PathVariable Long id) { setupService.deletePod(id); }

    // --- EMPLOYEES ---
    @GetMapping("/employees")
    public List<EmployeeDto> listEmployees() { return setupService.listEmployees(); }

    @PostMapping("/employees")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeDto createEmployee(@Valid @RequestBody EmployeeRequest req) { return setupService.createEmployee(req); }

    @PutMapping("/employees/{id}")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    public EmployeeDto updateEmployee(@PathVariable Long id, @Valid @RequestBody EmployeeRequest req) { return setupService.updateEmployee(id, req); }

    @DeleteMapping("/employees/{id}")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEmployee(@PathVariable Long id) { setupService.deleteEmployee(id); }

    // --- BRANDS ---
    @GetMapping("/brands")
    public List<BrandDto> listBrands() { return setupService.listBrands(); }

    @PostMapping("/brands")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public BrandDto createBrand(@Valid @RequestBody BrandRequest req) { return setupService.createBrand(req); }

    @PutMapping("/brands/{id}")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    public BrandDto updateBrand(@PathVariable Long id, @Valid @RequestBody BrandRequest req) { return setupService.updateBrand(id, req); }

    @DeleteMapping("/brands/{id}")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBrand(@PathVariable Long id) { setupService.deleteBrand(id); }

    // --- PROCESSES ---
    @GetMapping("/processes")
    public List<ProcessDto> listProcesses() { return setupService.listProcesses(); }

    @PostMapping("/processes")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProcessDto createProcess(@Valid @RequestBody ProcessRequest req) { return setupService.createProcess(req); }

    @PutMapping("/processes/{id}")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    public ProcessDto updateProcess(@PathVariable Long id, @Valid @RequestBody ProcessRequest req) { return setupService.updateProcess(id, req); }

    @DeleteMapping("/processes/{id}")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProcess(@PathVariable Long id) { setupService.deleteProcess(id); }

    // --- PROCESS DAY RULES ---
    @GetMapping("/process-day-rules")
    public List<ProcessDayRuleDto> listProcessDayRules() { return setupService.listProcessDayRules(); }

    @PostMapping("/process-day-rules")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProcessDayRuleDto createProcessDayRule(@Valid @RequestBody ProcessDayRuleRequest req) { return setupService.createProcessDayRule(req); }

    @DeleteMapping("/process-day-rules/{id}")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProcessDayRule(@PathVariable Long id) { setupService.deleteProcessDayRule(id); }

    // --- ASSIGNMENTS ---
    @GetMapping("/assignments")
    public List<AssignmentDto> listAssignments() { return setupService.listAssignments(); }

    @PostMapping("/assignments")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentDto createAssignment(@Valid @RequestBody AssignmentRequest req) { return setupService.createAssignment(req); }

    @DeleteMapping("/assignments/{id}")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAssignment(@PathVariable Long id) { setupService.deleteAssignment(id); }

    // --- HOLIDAYS ---
    @GetMapping("/holidays")
    public List<PublicHolidayDto> listHolidays() { return setupService.listHolidays(); }

    @PostMapping("/holidays")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    public PublicHolidayDto createHoliday(@Valid @RequestBody PublicHolidayRequest req) { return setupService.createHoliday(req); }

    @DeleteMapping("/holidays/{id}")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteHoliday(@PathVariable Long id) { setupService.deleteHoliday(id); }

    // --- WEEKLY OFF RULES ---
    @GetMapping("/weekly-off-rules")
    public List<WeeklyOffRuleDto> listWeeklyOffRules() { return setupService.listWeeklyOffRules(); }

    @PostMapping("/weekly-off-rules")
    @PreAuthorize("hasAnyRole('OPS_MANAGER', 'POD_LEAD')")
    public WeeklyOffRuleDto upsertWeeklyOffRule(@Valid @RequestBody WeeklyOffRuleRequest req) { return setupService.upsertWeeklyOffRule(req); }

    // --- TIME OFF ---
    @GetMapping("/time-off")
    public List<TimeOffDto> listTimeOffs() { return setupService.listTimeOffs(); }

    @PostMapping("/time-off")
    @PreAuthorize("hasAnyRole('OPS_MANAGER', 'POD_LEAD', 'EMPLOYEE')")
    @ResponseStatus(HttpStatus.CREATED)
    public TimeOffDto createTimeOff(@Valid @RequestBody TimeOffRequest req) { return setupService.createTimeOff(req); }

    @DeleteMapping("/time-off/{id}")
    @PreAuthorize("hasRole('OPS_MANAGER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTimeOff(@PathVariable Long id) { setupService.deleteTimeOff(id); }
}
