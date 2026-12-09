package com.rooster.service;

import com.rooster.domain.*;
import com.rooster.dto.RosterDtos.*;
import com.rooster.engine.*;
import com.rooster.engine.model.*;
import com.rooster.engine.model.RosterInput.*;
import com.rooster.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class RosterService {

    private final PodRepository podRepo;
    private final EmployeeRepository empRepo;
    private final BrandRepository brandRepo;
    private final ProcessRepository processRepo;
    private final ProcessDayRuleRepository dayRuleRepo;
    private final AssignmentRepository assignmentRepo;
    private final PublicHolidayRepository holidayRepo;
    private final WeeklyOffRuleRepository weeklyOffRuleRepo;
    private final TimeOffRepository timeOffRepo;
    private final RosterRepository rosterRepo;
    private final RosterEntryRepository entryRepo;
    private final ConflictRepository conflictRepo;
    private final ChangeLogRepository changeLogRepo;

    private final RosterGenerator rosterGenerator;
    private final DemandCalculator demandCalculator;
    private final RosterValidator rosterValidator;
    private final SuggestionEngine suggestionEngine;

    public RosterService(
            PodRepository podRepo,
            EmployeeRepository empRepo,
            BrandRepository brandRepo,
            ProcessRepository processRepo,
            ProcessDayRuleRepository dayRuleRepo,
            AssignmentRepository assignmentRepo,
            PublicHolidayRepository holidayRepo,
            WeeklyOffRuleRepository weeklyOffRuleRepo,
            TimeOffRepository timeOffRepo,
            RosterRepository rosterRepo,
            RosterEntryRepository entryRepo,
            ConflictRepository conflictRepo,
            ChangeLogRepository changeLogRepo,
            RosterGenerator rosterGenerator,
            DemandCalculator demandCalculator,
            RosterValidator rosterValidator,
            SuggestionEngine suggestionEngine
    ) {
        this.podRepo = podRepo;
        this.empRepo = empRepo;
        this.brandRepo = brandRepo;
        this.processRepo = processRepo;
        this.dayRuleRepo = dayRuleRepo;
        this.assignmentRepo = assignmentRepo;
        this.holidayRepo = holidayRepo;
        this.weeklyOffRuleRepo = weeklyOffRuleRepo;
        this.timeOffRepo = timeOffRepo;
        this.rosterRepo = rosterRepo;
        this.entryRepo = entryRepo;
        this.conflictRepo = conflictRepo;
        this.changeLogRepo = changeLogRepo;
        this.rosterGenerator = rosterGenerator;
        this.demandCalculator = demandCalculator;
        this.rosterValidator = rosterValidator;
        this.suggestionEngine = suggestionEngine;
    }

    public RosterSummaryDto generateRoster(int year, int month) {
        RosterInput input = buildRosterInput(year, month);
        RosterOutput output = rosterGenerator.generate(input);

        Roster roster = rosterRepo.findByYearAndMonth(year, month).orElseGet(Roster::new);
        roster.setYear(year);
        roster.setMonth(month);
        roster.setStatus(RosterStatus.DRAFT);
        roster.setGeneratedAt(OffsetDateTime.now());
        roster.setOverrideReason(null);
        roster = rosterRepo.save(roster);

        entryRepo.deleteByRosterId(roster.getId());
        entryRepo.flush();
        conflictRepo.deleteByRosterId(roster.getId());
        conflictRepo.flush();

        Long rosterId = roster.getId();
        List<RosterEntry> entryEntities = output.entries().stream().map(e -> {
            RosterEntry re = new RosterEntry();
            re.setRosterId(rosterId);
            re.setEmployeeId(e.employeeId());
            re.setDate(e.date());
            re.setStatus(e.status());
            re.setSource(e.source());
            return re;
        }).toList();
        entryRepo.saveAll(entryEntities);

        List<ConflictEntity> conflictEntities = output.conflicts().stream().map(c -> toConflictEntity(rosterId, c)).toList();
        conflictRepo.saveAll(conflictEntities);

        return toSummaryDto(roster, conflictEntities);
    }

    @Transactional(readOnly = true)
    public RosterDetailDto getRosterDetail(Long rosterId, Long podId, Long brandId, Long processId, Long employeeId) {
        Roster roster = rosterRepo.findById(rosterId)
                .orElseThrow(() -> new EntityNotFoundException("Roster not found: " + rosterId));

        Map<Long, Pod> pods = podRepo.findAll().stream().collect(Collectors.toMap(Pod::getId, p -> p));
        Map<Long, Employee> emps = empRepo.findAll().stream().collect(Collectors.toMap(Employee::getId, e -> e));
        List<Assignment> assignments = assignmentRepo.findAll();
        List<ProcessEntity> processes = processRepo.findAll();
        Map<Long, ProcessEntity> procMap = processes.stream().collect(Collectors.toMap(ProcessEntity::getId, p -> p));

        // Determine matching employee IDs if filters are provided
        Set<Long> allowedEmpIds = emps.values().stream()
                .filter(Employee::isActive)
                .filter(e -> podId == null || Objects.equals(e.getPodId(), podId))
                .filter(e -> employeeId == null || Objects.equals(e.getId(), employeeId))
                .map(Employee::getId)
                .collect(Collectors.toSet());

        if (brandId != null || processId != null) {
            Set<Long> matchingProcIds = processes.stream()
                    .filter(p -> brandId == null || Objects.equals(p.getBrandId(), brandId))
                    .filter(p -> processId == null || Objects.equals(p.getId(), processId))
                    .map(ProcessEntity::getId)
                    .collect(Collectors.toSet());
            Set<Long> empsInProc = assignments.stream()
                    .filter(a -> matchingProcIds.contains(a.getProcessId()))
                    .map(Assignment::getEmployeeId)
                    .collect(Collectors.toSet());
            allowedEmpIds.retainAll(empsInProc);
        }

        List<RosterEntry> allEntries = entryRepo.findByRosterIdOrderByEmployeeIdAscDateAsc(rosterId);
        List<RosterEntryDto> filteredEntries = allEntries.stream()
                .filter(e -> allowedEmpIds.contains(e.getEmployeeId()))
                .map(e -> {
                    Employee emp = emps.get(e.getEmployeeId());
                    Pod pod = (emp != null && emp.getPodId() != null) ? pods.get(emp.getPodId()) : null;
                    return new RosterEntryDto(
                            e.getId(), e.getEmployeeId(),
                            emp != null ? emp.getName() : "Unknown",
                            pod != null ? pod.getId() : null,
                            pod != null ? pod.getName() : "Unassigned",
                            e.getDate(), e.getStatus(), e.getSource()
                    );
                })
                .toList();

        List<ConflictEntity> allConflicts = conflictRepo.findByRosterIdOrderBySeverityAscDateAsc(rosterId);
        List<ConflictDto> conflictDtos = allConflicts.stream()
                .filter(c -> brandId == null || Objects.equals(c.getBrandId(), brandId))
                .filter(c -> processId == null || Objects.equals(c.getProcessId(), processId))
                .filter(c -> employeeId == null || Objects.equals(c.getEmployeeId(), employeeId))
                .map(this::toConflictDto)
                .toList();

        List<ProcessCoverageDayDto> coverage = getCoverage(rosterId, brandId, processId);

        return new RosterDetailDto(toSummaryDto(roster, allConflicts), filteredEntries, coverage.isEmpty() ? List.of() : conflictDtos, coverage);
    }

    @Transactional(readOnly = true)
    public List<ProcessCoverageDayDto> getCoverage(Long rosterId, Long brandId, Long processId) {
        Roster roster = rosterRepo.findById(rosterId)
                .orElseThrow(() -> new EntityNotFoundException("Roster not found: " + rosterId));
        RosterInput input = buildRosterInput(roster.getYear(), roster.getMonth());
        Map<Long, Map<LocalDate, Integer>> demand = demandCalculator.calculateDemand(input);
        Map<Long, Map<LocalDate, EntryStatus>> grid = loadGrid(rosterId);
        return computeCoverageList(input, demand, grid, brandId, processId);
    }

    @Transactional(readOnly = true)
    public List<ConflictDto> getConflicts(Long rosterId) {
        return conflictRepo.findByRosterIdOrderBySeverityAscDateAsc(rosterId).stream()
                .map(this::toConflictDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public EditEntryPreviewDto previewEditEntry(Long rosterId, EditEntryRequest req) {
        Roster roster = rosterRepo.findById(rosterId)
                .orElseThrow(() -> new EntityNotFoundException("Roster not found: " + rosterId));
        Employee emp = empRepo.findById(req.employeeId())
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + req.employeeId()));

        RosterInput input = buildRosterInput(roster.getYear(), roster.getMonth());
        Map<Long, Map<LocalDate, Integer>> demand = demandCalculator.calculateDemand(input);
        Map<Long, Map<LocalDate, EntryStatus>> beforeGrid = loadGrid(rosterId);
        EntryStatus currentStatus = beforeGrid.getOrDefault(req.employeeId(), Map.of())
                .getOrDefault(req.date(), EntryStatus.WORKING);

        List<ProcessCoverageDayDto> beforeCov = computeCoverageListForDate(input, demand, beforeGrid, req.date());

        Map<Long, Map<LocalDate, EntryStatus>> afterGrid = deepCopyGrid(beforeGrid);
        afterGrid.computeIfAbsent(req.employeeId(), k -> new HashMap<>()).put(req.date(), req.status());

        List<ProcessCoverageDayDto> afterCov = computeCoverageListForDate(input, demand, afterGrid, req.date());
        List<ConflictDto> newConflicts = rosterValidator.validate(input, afterGrid, demand).stream()
                .filter(c -> req.date().equals(c.date()) || Objects.equals(req.employeeId(), c.employeeId()))
                .map(this::toConflictDto)
                .toList();

        return new EditEntryPreviewDto(
                emp.getId(), emp.getName(), req.date(), currentStatus, req.status(),
                beforeCov, afterCov, newConflicts
        );
    }

    public List<ConflictDto> editEntry(Long rosterId, EditEntryRequest req) {
        Roster roster = rosterRepo.findById(rosterId)
                .orElseThrow(() -> new EntityNotFoundException("Roster not found: " + rosterId));
        Employee emp = empRepo.findById(req.employeeId())
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + req.employeeId()));

        RosterEntry entry = entryRepo.findByRosterIdAndEmployeeIdAndDate(rosterId, req.employeeId(), req.date())
                .orElseThrow(() -> new EntityNotFoundException("Roster entry not found for employee " + req.employeeId() + " on " + req.date()));

        EntryStatus before = entry.getStatus();
        entry.setStatus(req.status());
        entry.setSource(EntrySource.MANUAL);
        entryRepo.save(entry);

        logChange(rosterId, "Operations Manager",
                "Edited " + emp.getName() + " on " + req.date() + (req.reason() != null ? " (" + req.reason() + ")" : ""),
                before.name(), req.status().name());

        return revalidateAndSaveConflicts(roster);
    }

    @Transactional(readOnly = true)
    public ChangePreviewDto previewChange(Long rosterId, ChangeRequest req) {
        if (req.endDate().isBefore(req.startDate())) {
            throw new IllegalArgumentException("endDate must not be before startDate");
        }
        Roster roster = rosterRepo.findById(rosterId)
                .orElseThrow(() -> new EntityNotFoundException("Roster not found: " + rosterId));
        Employee emp = empRepo.findById(req.employeeId())
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + req.employeeId()));

        RosterInput input = buildRosterInput(roster.getYear(), roster.getMonth());
        Map<Long, Map<LocalDate, Integer>> demand = demandCalculator.calculateDemand(input);
        Map<Long, Map<LocalDate, EntryStatus>> beforeGrid = loadGrid(rosterId);
        Map<Long, Map<LocalDate, EntryStatus>> afterGrid = deepCopyGrid(beforeGrid);

        for (LocalDate d = req.startDate(); !d.isAfter(req.endDate()); d = d.plusDays(1)) {
            if (d.getYear() == roster.getYear() && d.getMonthValue() == roster.getMonth()) {
                afterGrid.computeIfAbsent(req.employeeId(), k -> new HashMap<>()).put(d, req.targetStatus());
                if (req.coverEmployeeId() != null) {
                    afterGrid.computeIfAbsent(req.coverEmployeeId(), k -> new HashMap<>()).put(d, EntryStatus.WORKING);
                }
            }
        }

        Map<Long, EngineBrand> brandMap = input.brands().stream().collect(Collectors.toMap(EngineBrand::id, b -> b));
        Map<Long, List<Long>> allAssignedByProc = new HashMap<>();
        for (EngineAssignment a : input.assignments()) {
            allAssignedByProc.computeIfAbsent(a.processId(), k -> new ArrayList<>()).add(a.employeeId());
        }

        List<ImpactedProcessDto> impacts = new ArrayList<>();
        boolean hasGaps = false;

        for (LocalDate d = req.startDate(); !d.isAfter(req.endDate()); d = d.plusDays(1)) {
            if (d.getYear() != roster.getYear() || d.getMonthValue() != roster.getMonth()) continue;

            for (EngineProcess p : input.processes()) {
                int reqStaff = demand.getOrDefault(p.id(), Map.of()).getOrDefault(d, 0);
                if (reqStaff <= 0) continue;

                List<Long> assigned = allAssignedByProc.getOrDefault(p.id(), List.of());
                if (!assigned.contains(req.employeeId())) continue;

                int beforeAct = countWorking(assigned, d, beforeGrid);
                int afterAct = countWorking(assigned, d, afterGrid);
                if (afterAct < reqStaff) {
                    hasGaps = true;
                    EngineBrand b = brandMap.get(p.brandId());
                    List<SuggestedFix> fixes = suggestionEngine.suggestFixes(input, afterGrid, demand, p.id(), d);
                    impacts.add(new ImpactedProcessDto(
                            b != null ? b.id() : null, b != null ? b.name() : null,
                            p.id(), p.name(), d, reqStaff, beforeAct, afterAct, fixes
                    ));
                }
            }
        }

        return new ChangePreviewDto(emp.getId(), emp.getName(), req.startDate(), req.endDate(), req.targetStatus(), impacts, hasGaps);
    }

    public List<ConflictDto> applyChange(Long rosterId, ChangeRequest req) {
        if (req.endDate().isBefore(req.startDate())) {
            throw new IllegalArgumentException("endDate must not be before startDate");
        }
        Roster roster = rosterRepo.findById(rosterId)
                .orElseThrow(() -> new EntityNotFoundException("Roster not found: " + rosterId));
        Employee emp = empRepo.findById(req.employeeId())
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + req.employeeId()));

        // Persist TimeOff if LEAVE or COMP_OFF
        if (req.targetStatus() == EntryStatus.LEAVE || req.targetStatus() == EntryStatus.COMP_OFF) {
            TimeOff to = new TimeOff();
            to.setEmployeeId(req.employeeId());
            to.setStartDate(req.startDate());
            to.setEndDate(req.endDate());
            to.setType(req.targetStatus() == EntryStatus.LEAVE ? TimeOffType.LEAVE : TimeOffType.COMP_OFF);
            to.setStatus(TimeOffStatus.APPROVED);
            to.setReason(req.reason());
            timeOffRepo.save(to);
        }

        EntrySource newSource = (req.targetStatus() == EntryStatus.LEAVE || req.targetStatus() == EntryStatus.COMP_OFF)
                ? EntrySource.LOCKED : EntrySource.MANUAL;

        for (LocalDate d = req.startDate(); !d.isAfter(req.endDate()); d = d.plusDays(1)) {
            if (d.getYear() != roster.getYear() || d.getMonthValue() != roster.getMonth()) continue;
            RosterEntry entry = entryRepo.findByRosterIdAndEmployeeIdAndDate(rosterId, req.employeeId(), d)
                    .orElse(null);
            if (entry != null) {
                String before = entry.getStatus().name();
                entry.setStatus(req.targetStatus());
                entry.setSource(newSource);
                entryRepo.save(entry);

                logChange(rosterId, "Operations Manager",
                        "Applied " + req.targetStatus() + " for " + emp.getName() + " on " + d +
                                (req.reason() != null ? " (" + req.reason() + ")" : ""),
                        before, req.targetStatus().name());
            }

            if (req.coverEmployeeId() != null) {
                Employee cover = empRepo.findById(req.coverEmployeeId()).orElse(null);
                RosterEntry coverEntry = entryRepo.findByRosterIdAndEmployeeIdAndDate(rosterId, req.coverEmployeeId(), d)
                        .orElse(null);
                if (coverEntry != null && cover != null) {
                    String beforeCover = coverEntry.getStatus().name();
                    coverEntry.setStatus(EntryStatus.WORKING);
                    coverEntry.setSource(EntrySource.MANUAL);
                    entryRepo.save(coverEntry);
                    logChange(rosterId, "Operations Manager",
                            "Assigned backup cover " + cover.getName() + " on " + d,
                            beforeCover, EntryStatus.WORKING.name());
                }
            }
        }

        return revalidateAndSaveConflicts(roster);
    }

    public RosterSummaryDto publishRoster(Long rosterId, String overrideReason) {
        Roster roster = rosterRepo.findById(rosterId)
                .orElseThrow(() -> new EntityNotFoundException("Roster not found: " + rosterId));
        List<ConflictEntity> conflicts = conflictRepo.findByRosterIdOrderBySeverityAscDateAsc(rosterId);
        long mandatoryCount = conflicts.stream().filter(c -> c.getSeverity() == ConflictSeverity.MANDATORY).count();
        if (mandatoryCount > 0 && (overrideReason == null || overrideReason.isBlank())) {
            throw new IllegalStateException("Cannot publish roster with " + mandatoryCount + " open mandatory conflict(s) without an override reason.");
        }
        roster.setStatus(RosterStatus.PUBLISHED);
        roster.setOverrideReason(overrideReason);
        roster = rosterRepo.save(roster);
        logChange(rosterId, "Operations Manager", "Published roster" + (overrideReason != null ? " (override: " + overrideReason + ")" : ""),
                RosterStatus.DRAFT.name(), RosterStatus.PUBLISHED.name());
        return toSummaryDto(roster, conflicts);
    }

    @Transactional(readOnly = true)
    public String exportCsv(Long rosterId) {
        Roster roster = rosterRepo.findById(rosterId)
                .orElseThrow(() -> new EntityNotFoundException("Roster not found: " + rosterId));
        YearMonth ym = YearMonth.of(roster.getYear(), roster.getMonth());
        int days = ym.lengthOfMonth();

        Map<Long, Employee> emps = empRepo.findAllByOrderByIdAsc().stream()
                .collect(Collectors.toMap(Employee::getId, e -> e, (a, b) -> a, LinkedHashMap::new));
        Map<Long, Pod> pods = podRepo.findAll().stream().collect(Collectors.toMap(Pod::getId, p -> p));
        Map<Long, Map<LocalDate, EntryStatus>> grid = loadGrid(rosterId);

        StringBuilder sb = new StringBuilder();
        sb.append("Employee,Pod,Role");
        for (int d = 1; d <= days; d++) {
            sb.append(",").append(ym.atDay(d));
        }
        sb.append("\n");

        for (Employee e : emps.values()) {
            if (!e.isActive()) continue;
            Pod pod = e.getPodId() != null ? pods.get(e.getPodId()) : null;
            sb.append(escapeCsvCell(e.getName())).append(",");
            sb.append(escapeCsvCell(pod != null ? pod.getName() : "Unassigned")).append(",");
            sb.append(escapeCsvCell(e.getRole()));
            Map<LocalDate, EntryStatus> empGrid = grid.getOrDefault(e.getId(), Map.of());
            for (int d = 1; d <= days; d++) {
                EntryStatus st = empGrid.getOrDefault(ym.atDay(d), EntryStatus.WORKING);
                sb.append(",").append(st.getShortLabel());
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public List<ChangeLogDto> getChangeLogs(Long rosterId) {
        return changeLogRepo.findByRosterIdOrderByCreatedAtDesc(rosterId).stream()
                .map(c -> new ChangeLogDto(c.getId(), c.getRosterId(), c.getWho(), c.getWhat(),
                        c.getBeforeState(), c.getAfterState(), c.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public DashboardDto getDashboard(int year, int month) {
        Roster roster = rosterRepo.findByYearAndMonth(year, month).orElse(null);
        int totalEmployees = (int) empRepo.findAll().stream().filter(Employee::isActive).count();
        int totalBrands = (int) brandRepo.count();
        int totalProcesses = (int) processRepo.count();

        if (roster == null) {
            return new DashboardDto(null, totalEmployees, totalBrands, totalProcesses, 0, 0, 0, 0, 100.0, List.of());
        }

        List<ConflictEntity> conflicts = conflictRepo.findByRosterIdOrderBySeverityAscDateAsc(roster.getId());
        int mandatory = (int) conflicts.stream().filter(c -> c.getSeverity() == ConflictSeverity.MANDATORY).count();
        int preference = (int) conflicts.stream().filter(c -> c.getSeverity() == ConflictSeverity.PREFERENCE).count();

        List<ProcessCoverageDayDto> cov = getCoverage(roster.getId(), null, null);
        int operatingDays = (int) cov.stream().filter(c -> c.required() > 0).count();
        int coveredDays = (int) cov.stream().filter(c -> c.required() > 0 && !c.hasGap()).count();
        double pct = operatingDays == 0 ? 100.0 : Math.round((coveredDays * 1000.0) / operatingDays) / 10.0;

        List<ConflictDto> topConflicts = conflicts.stream().limit(5).map(this::toConflictDto).toList();
        return new DashboardDto(
                toSummaryDto(roster, conflicts), totalEmployees, totalBrands, totalProcesses,
                mandatory, preference, operatingDays, coveredDays, pct, topConflicts
        );
    }

    @Transactional(readOnly = true)
    public RosterSummaryDto findByYearMonth(int year, int month) {
        Roster roster = rosterRepo.findByYearAndMonth(year, month)
                .orElseThrow(() -> new EntityNotFoundException("No roster generated for " + year + "-" + month));
        List<ConflictEntity> conflicts = conflictRepo.findByRosterIdOrderBySeverityAscDateAsc(roster.getId());
        return toSummaryDto(roster, conflicts);
    }

    private List<ConflictDto> revalidateAndSaveConflicts(Roster roster) {
        RosterInput input = buildRosterInput(roster.getYear(), roster.getMonth());
        Map<Long, Map<LocalDate, Integer>> demand = demandCalculator.calculateDemand(input);
        Map<Long, Map<LocalDate, EntryStatus>> grid = loadGrid(roster.getId());
        List<EngineConflict> validated = rosterValidator.validate(input, grid, demand);

        conflictRepo.deleteByRosterId(roster.getId());
        conflictRepo.flush();
        List<ConflictEntity> saved = conflictRepo.saveAll(
                validated.stream().map(c -> toConflictEntity(roster.getId(), c)).toList()
        );
        return saved.stream().map(this::toConflictDto).toList();
    }

    private RosterInput buildRosterInput(int year, int month) {
        List<EngineEmployee> emps = empRepo.findAllByOrderByIdAsc().stream()
                .map(e -> new EngineEmployee(e.getId(), e.getName(), e.getPodId(), e.getRole(), e.isActive()))
                .toList();
        List<EngineBrand> brands = brandRepo.findAllByOrderByIdAsc().stream()
                .map(b -> new EngineBrand(b.getId(), b.getName(), b.getCalendarType()))
                .toList();
        List<EngineProcess> procs = processRepo.findAllByOrderByIdAsc().stream()
                .map(p -> new EngineProcess(p.getId(), p.getBrandId(), p.getName(), p.getCalendarType(), p.getDefaultMinStaff()))
                .toList();
        List<EngineDayRule> rules = dayRuleRepo.findAll().stream()
                .map(r -> new EngineDayRule(
                        r.getProcessId(),
                        r.getWeekday() != null ? DayOfWeek.valueOf(r.getWeekday().toUpperCase()) : null,
                        r.getSpecificDate(),
                        r.getMinStaff()))
                .toList();
        List<EngineAssignment> assignments = assignmentRepo.findAll().stream()
                .map(a -> new EngineAssignment(a.getEmployeeId(), a.getProcessId(), a.isBackup()))
                .toList();
        List<EngineHoliday> holidays = holidayRepo.findAllByOrderByDateAsc().stream()
                .map(h -> new EngineHoliday(h.getDate(), h.getName(), h.isAppliesToAll(), h.getBrandIds()))
                .toList();
        List<EngineWeeklyOffRule> offRules = weeklyOffRuleRepo.findAll().stream()
                .map(r -> new EngineWeeklyOffRule(
                        r.getEmployeeId(),
                        r.getOffsPerWeek(),
                        r.getPreferredDays().stream().map(d -> DayOfWeek.valueOf(d.toUpperCase())).toList(),
                        r.isMandatory()))
                .toList();
        List<EngineTimeOff> timeOffs = timeOffRepo.findAllByOrderByStartDateAsc().stream()
                .map(t -> new EngineTimeOff(t.getEmployeeId(), t.getStartDate(), t.getEndDate(), t.getType(), t.getStatus()))
                .toList();

        return new RosterInput(year, month, emps, brands, procs, rules, assignments, holidays, offRules, timeOffs);
    }

    private Map<Long, Map<LocalDate, EntryStatus>> loadGrid(Long rosterId) {
        Map<Long, Map<LocalDate, EntryStatus>> grid = new HashMap<>();
        for (RosterEntry re : entryRepo.findByRosterIdOrderByEmployeeIdAscDateAsc(rosterId)) {
            grid.computeIfAbsent(re.getEmployeeId(), k -> new HashMap<>()).put(re.getDate(), re.getStatus());
        }
        return grid;
    }

    private Map<Long, Map<LocalDate, EntryStatus>> deepCopyGrid(Map<Long, Map<LocalDate, EntryStatus>> src) {
        Map<Long, Map<LocalDate, EntryStatus>> copy = new HashMap<>();
        src.forEach((k, v) -> copy.put(k, new HashMap<>(v)));
        return copy;
    }

    private List<ProcessCoverageDayDto> computeCoverageList(
            RosterInput input,
            Map<Long, Map<LocalDate, Integer>> demand,
            Map<Long, Map<LocalDate, EntryStatus>> grid,
            Long brandIdFilter,
            Long processIdFilter
    ) {
        YearMonth ym = YearMonth.of(input.year(), input.month());
        int days = ym.lengthOfMonth();
        Map<Long, EngineBrand> brandMap = input.brands().stream().collect(Collectors.toMap(EngineBrand::id, b -> b));
        Map<Long, List<Long>> assignedByProc = new HashMap<>();
        for (EngineAssignment a : input.assignments()) {
            assignedByProc.computeIfAbsent(a.processId(), k -> new ArrayList<>()).add(a.employeeId());
        }

        List<ProcessCoverageDayDto> result = new ArrayList<>();
        for (EngineProcess p : input.processes()) {
            if (brandIdFilter != null && !Objects.equals(p.brandId(), brandIdFilter)) continue;
            if (processIdFilter != null && !Objects.equals(p.id(), processIdFilter)) continue;
            EngineBrand b = brandMap.get(p.brandId());
            List<Long> assigned = assignedByProc.getOrDefault(p.id(), List.of());

            for (int d = 1; d <= days; d++) {
                LocalDate date = ym.atDay(d);
                int req = demand.getOrDefault(p.id(), Map.of()).getOrDefault(date, 0);
                int act = countWorking(assigned, date, grid);
                result.add(new ProcessCoverageDayDto(
                        p.id(), p.name(), p.brandId(), b != null ? b.name() : null,
                        date, req, act, req > 0 && act < req
                ));
            }
        }
        return result;
    }

    private List<ProcessCoverageDayDto> computeCoverageListForDate(
            RosterInput input,
            Map<Long, Map<LocalDate, Integer>> demand,
            Map<Long, Map<LocalDate, EntryStatus>> grid,
            LocalDate date
    ) {
        Map<Long, EngineBrand> brandMap = input.brands().stream().collect(Collectors.toMap(EngineBrand::id, b -> b));
        Map<Long, List<Long>> assignedByProc = new HashMap<>();
        for (EngineAssignment a : input.assignments()) {
            assignedByProc.computeIfAbsent(a.processId(), k -> new ArrayList<>()).add(a.employeeId());
        }
        List<ProcessCoverageDayDto> result = new ArrayList<>();
        for (EngineProcess p : input.processes()) {
            int req = demand.getOrDefault(p.id(), Map.of()).getOrDefault(date, 0);
            int act = countWorking(assignedByProc.getOrDefault(p.id(), List.of()), date, grid);
            EngineBrand b = brandMap.get(p.brandId());
            result.add(new ProcessCoverageDayDto(p.id(), p.name(), p.brandId(), b != null ? b.name() : null,
                    date, req, act, req > 0 && act < req));
        }
        return result;
    }

    private int countWorking(List<Long> empIds, LocalDate date, Map<Long, Map<LocalDate, EntryStatus>> grid) {
        int c = 0;
        for (Long id : empIds) {
            if (grid.getOrDefault(id, Map.of()).get(date) == EntryStatus.WORKING) c++;
        }
        return c;
    }

    private String escapeCsvCell(String value) {
        if (value == null) return "\"\"";
        String s = value;
        if (!s.isEmpty()) {
            char first = s.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                s = "'" + s;
            }
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private void logChange(Long rosterId, String fallbackWho, String what, String before, String after) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String actor = (auth != null && auth.isAuthenticated() && auth.getName() != null && !"anonymousUser".equals(auth.getName()))
                ? auth.getName()
                : fallbackWho;
        ChangeLog cl = new ChangeLog();
        cl.setRosterId(rosterId);
        cl.setWho(actor);
        cl.setWhat(what);
        cl.setBeforeState(before);
        cl.setAfterState(after);
        changeLogRepo.save(cl);
    }

    private ConflictEntity toConflictEntity(Long rosterId, EngineConflict c) {
        ConflictEntity ce = new ConflictEntity();
        ce.setRosterId(rosterId);
        ce.setSeverity(c.severity());
        ce.setType(c.type());
        ce.setBrandId(c.brandId());
        ce.setProcessId(c.processId());
        ce.setEmployeeId(c.employeeId());
        ce.setDate(c.date());
        ce.setMessage(c.message());
        ce.setSuggestedFixJson(c.suggestedFixes() != null ? c.suggestedFixes() : List.of());
        return ce;
    }

    private ConflictDto toConflictDto(ConflictEntity ce) {
        String brandName = ce.getBrandId() != null ? brandRepo.findById(ce.getBrandId()).map(Brand::getName).orElse(null) : null;
        String procName = ce.getProcessId() != null ? processRepo.findById(ce.getProcessId()).map(ProcessEntity::getName).orElse(null) : null;
        String empName = ce.getEmployeeId() != null ? empRepo.findById(ce.getEmployeeId()).map(Employee::getName).orElse(null) : null;
        return new ConflictDto(
                ce.getId(), ce.getSeverity(), ce.getType(),
                ce.getBrandId(), brandName, ce.getProcessId(), procName,
                ce.getEmployeeId(), empName, ce.getDate(), ce.getMessage(), ce.getSuggestedFixJson()
        );
    }

    private ConflictDto toConflictDto(EngineConflict c) {
        return new ConflictDto(
                null, c.severity(), c.type(), c.brandId(), c.brandName(),
                c.processId(), c.processName(), c.employeeId(), c.employeeName(),
                c.date(), c.message(), c.suggestedFixes()
        );
    }

    private RosterSummaryDto toSummaryDto(Roster r, List<ConflictEntity> conflicts) {
        int mandatory = (int) conflicts.stream().filter(c -> c.getSeverity() == ConflictSeverity.MANDATORY).count();
        int preference = (int) conflicts.stream().filter(c -> c.getSeverity() == ConflictSeverity.PREFERENCE).count();
        return new RosterSummaryDto(r.getId(), r.getYear(), r.getMonth(), r.getStatus(), r.getGeneratedAt(), r.getOverrideReason(), mandatory, preference);
    }
}
