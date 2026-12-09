package com.rooster.service;

import com.rooster.domain.*;
import com.rooster.dto.SetupDtos.*;
import com.rooster.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class SetupService {

    private final PodRepository podRepo;
    private final EmployeeRepository empRepo;
    private final BrandRepository brandRepo;
    private final ProcessRepository processRepo;
    private final ProcessDayRuleRepository dayRuleRepo;
    private final AssignmentRepository assignmentRepo;
    private final PublicHolidayRepository holidayRepo;
    private final WeeklyOffRuleRepository weeklyOffRuleRepo;
    private final TimeOffRepository timeOffRepo;

    public SetupService(
            PodRepository podRepo,
            EmployeeRepository empRepo,
            BrandRepository brandRepo,
            ProcessRepository processRepo,
            ProcessDayRuleRepository dayRuleRepo,
            AssignmentRepository assignmentRepo,
            PublicHolidayRepository holidayRepo,
            WeeklyOffRuleRepository weeklyOffRuleRepo,
            TimeOffRepository timeOffRepo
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
    }

    // --- PODS ---
    @Transactional(readOnly = true)
    public List<PodDto> listPods() {
        Map<Long, String> empNames = empRepo.findAll().stream()
                .collect(Collectors.toMap(Employee::getId, Employee::getName));
        return podRepo.findAll().stream()
                .sorted(Comparator.comparingLong(Pod::getId))
                .map(p -> new PodDto(p.getId(), p.getName(), p.getLeadEmployeeId(),
                        p.getLeadEmployeeId() != null ? empNames.get(p.getLeadEmployeeId()) : null))
                .toList();
    }

    public PodDto createPod(PodRequest req) {
        Pod p = new Pod();
        p.setName(req.name().trim());
        p.setLeadEmployeeId(req.leadEmployeeId());
        p = podRepo.save(p);
        String leadName = p.getLeadEmployeeId() != null
                ? empRepo.findById(p.getLeadEmployeeId()).map(Employee::getName).orElse(null) : null;
        return new PodDto(p.getId(), p.getName(), p.getLeadEmployeeId(), leadName);
    }

    public PodDto updatePod(Long id, PodRequest req) {
        Pod p = podRepo.findById(id).orElseThrow(() -> new EntityNotFoundException("Pod not found: " + id));
        p.setName(req.name().trim());
        p.setLeadEmployeeId(req.leadEmployeeId());
        p = podRepo.save(p);
        String leadName = p.getLeadEmployeeId() != null
                ? empRepo.findById(p.getLeadEmployeeId()).map(Employee::getName).orElse(null) : null;
        return new PodDto(p.getId(), p.getName(), p.getLeadEmployeeId(), leadName);
    }

    public void deletePod(Long id) {
        podRepo.deleteById(id);
    }

    // --- EMPLOYEES ---
    @Transactional(readOnly = true)
    public List<EmployeeDto> listEmployees() {
        Map<Long, String> podNames = podRepo.findAll().stream()
                .collect(Collectors.toMap(Pod::getId, Pod::getName));
        return empRepo.findAllByOrderByIdAsc().stream()
                .map(e -> new EmployeeDto(e.getId(), e.getName(), e.getEmail(), e.getPodId(),
                        e.getPodId() != null ? podNames.get(e.getPodId()) : null, e.getRole(), e.isActive()))
                .toList();
    }

    public EmployeeDto createEmployee(EmployeeRequest req) {
        Employee e = new Employee();
        e.setName(req.name().trim());
        e.setEmail(req.email().trim());
        e.setPodId(req.podId());
        e.setRole(req.role().trim());
        e.setActive(req.active());
        e = empRepo.save(e);
        String podName = e.getPodId() != null ? podRepo.findById(e.getPodId()).map(Pod::getName).orElse(null) : null;
        return new EmployeeDto(e.getId(), e.getName(), e.getEmail(), e.getPodId(), podName, e.getRole(), e.isActive());
    }

    public EmployeeDto updateEmployee(Long id, EmployeeRequest req) {
        Employee e = empRepo.findById(id).orElseThrow(() -> new EntityNotFoundException("Employee not found: " + id));
        e.setName(req.name().trim());
        e.setEmail(req.email().trim());
        e.setPodId(req.podId());
        e.setRole(req.role().trim());
        e.setActive(req.active());
        e = empRepo.save(e);
        String podName = e.getPodId() != null ? podRepo.findById(e.getPodId()).map(Pod::getName).orElse(null) : null;
        return new EmployeeDto(e.getId(), e.getName(), e.getEmail(), e.getPodId(), podName, e.getRole(), e.isActive());
    }

    public void deleteEmployee(Long id) {
        empRepo.deleteById(id);
    }

    // --- BRANDS ---
    @Transactional(readOnly = true)
    public List<BrandDto> listBrands() {
        return brandRepo.findAllByOrderByIdAsc().stream()
                .map(b -> new BrandDto(b.getId(), b.getName(), b.getCalendarType(), b.getNotes()))
                .toList();
    }

    public BrandDto createBrand(BrandRequest req) {
        Brand b = new Brand();
        b.setName(req.name().trim());
        b.setCalendarType(req.calendarType());
        b.setNotes(req.notes());
        b = brandRepo.save(b);
        return new BrandDto(b.getId(), b.getName(), b.getCalendarType(), b.getNotes());
    }

    public BrandDto updateBrand(Long id, BrandRequest req) {
        Brand b = brandRepo.findById(id).orElseThrow(() -> new EntityNotFoundException("Brand not found: " + id));
        b.setName(req.name().trim());
        b.setCalendarType(req.calendarType());
        b.setNotes(req.notes());
        b = brandRepo.save(b);
        return new BrandDto(b.getId(), b.getName(), b.getCalendarType(), b.getNotes());
    }

    public void deleteBrand(Long id) {
        brandRepo.deleteById(id);
    }

    // --- PROCESSES ---
    @Transactional(readOnly = true)
    public List<ProcessDto> listProcesses() {
        Map<Long, Brand> brands = brandRepo.findAll().stream()
                .collect(Collectors.toMap(Brand::getId, b -> b));
        return processRepo.findAllByOrderByIdAsc().stream()
                .map(p -> {
                    Brand b = brands.get(p.getBrandId());
                    return new ProcessDto(p.getId(), p.getBrandId(), b != null ? b.getName() : null,
                            p.getName(), p.getCalendarType(),
                            p.getCalendarType() != null ? p.getCalendarType() : (b != null ? b.getCalendarType() : null),
                            p.getDefaultMinStaff());
                })
                .toList();
    }

    public ProcessDto createProcess(ProcessRequest req) {
        Brand b = brandRepo.findById(req.brandId())
                .orElseThrow(() -> new EntityNotFoundException("Brand not found: " + req.brandId()));
        ProcessEntity p = new ProcessEntity();
        p.setBrandId(req.brandId());
        p.setName(req.name().trim());
        p.setCalendarType(req.calendarType());
        p.setDefaultMinStaff(req.defaultMinStaff());
        p = processRepo.save(p);
        return new ProcessDto(p.getId(), p.getBrandId(), b.getName(), p.getName(), p.getCalendarType(),
                p.getCalendarType() != null ? p.getCalendarType() : b.getCalendarType(), p.getDefaultMinStaff());
    }

    public ProcessDto updateProcess(Long id, ProcessRequest req) {
        ProcessEntity p = processRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Process not found: " + id));
        Brand b = brandRepo.findById(req.brandId())
                .orElseThrow(() -> new EntityNotFoundException("Brand not found: " + req.brandId()));
        p.setBrandId(req.brandId());
        p.setName(req.name().trim());
        p.setCalendarType(req.calendarType());
        p.setDefaultMinStaff(req.defaultMinStaff());
        p = processRepo.save(p);
        return new ProcessDto(p.getId(), p.getBrandId(), b.getName(), p.getName(), p.getCalendarType(),
                p.getCalendarType() != null ? p.getCalendarType() : b.getCalendarType(), p.getDefaultMinStaff());
    }

    public void deleteProcess(Long id) {
        processRepo.deleteById(id);
    }

    // --- PROCESS DAY RULES ---
    @Transactional(readOnly = true)
    public List<ProcessDayRuleDto> listProcessDayRules() {
        return dayRuleRepo.findAll().stream()
                .map(r -> new ProcessDayRuleDto(r.getId(), r.getProcessId(), r.getWeekday(), r.getSpecificDate(), r.getMinStaff()))
                .toList();
    }

    public ProcessDayRuleDto createProcessDayRule(ProcessDayRuleRequest req) {
        if (req.weekday() == null && req.specificDate() == null) {
            throw new IllegalArgumentException("Either weekday or specificDate must be provided");
        }
        ProcessDayRule r = new ProcessDayRule();
        r.setProcessId(req.processId());
        r.setWeekday(req.weekday());
        r.setSpecificDate(req.specificDate());
        r.setMinStaff(req.minStaff());
        r = dayRuleRepo.save(r);
        return new ProcessDayRuleDto(r.getId(), r.getProcessId(), r.getWeekday(), r.getSpecificDate(), r.getMinStaff());
    }

    public void deleteProcessDayRule(Long id) {
        dayRuleRepo.deleteById(id);
    }

    // --- ASSIGNMENTS ---
    @Transactional(readOnly = true)
    public List<AssignmentDto> listAssignments() {
        Map<Long, Employee> emps = empRepo.findAll().stream().collect(Collectors.toMap(Employee::getId, e -> e));
        Map<Long, ProcessEntity> procs = processRepo.findAll().stream().collect(Collectors.toMap(ProcessEntity::getId, p -> p));
        Map<Long, Brand> brands = brandRepo.findAll().stream().collect(Collectors.toMap(Brand::getId, b -> b));
        return assignmentRepo.findAll().stream()
                .sorted(Comparator.comparingLong(Assignment::getId))
                .map(a -> {
                    Employee e = emps.get(a.getEmployeeId());
                    ProcessEntity p = procs.get(a.getProcessId());
                    Brand b = p != null ? brands.get(p.getBrandId()) : null;
                    return new AssignmentDto(a.getId(), a.getEmployeeId(), e != null ? e.getName() : null,
                            a.getProcessId(), p != null ? p.getName() : null,
                            b != null ? b.getId() : null, b != null ? b.getName() : null, a.isBackup());
                })
                .toList();
    }

    public AssignmentDto createAssignment(AssignmentRequest req) {
        Employee e = empRepo.findById(req.employeeId())
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + req.employeeId()));
        ProcessEntity p = processRepo.findById(req.processId())
                .orElseThrow(() -> new EntityNotFoundException("Process not found: " + req.processId()));
        Brand b = brandRepo.findById(p.getBrandId()).orElse(null);

        Assignment a = assignmentRepo.findByEmployeeIdAndProcessId(req.employeeId(), req.processId())
                .orElse(new Assignment());
        a.setEmployeeId(req.employeeId());
        a.setProcessId(req.processId());
        a.setBackup(req.isBackup());
        a = assignmentRepo.save(a);
        return new AssignmentDto(a.getId(), a.getEmployeeId(), e.getName(), a.getProcessId(), p.getName(),
                b != null ? b.getId() : null, b != null ? b.getName() : null, a.isBackup());
    }

    public void deleteAssignment(Long id) {
        assignmentRepo.deleteById(id);
    }

    // --- PUBLIC HOLIDAYS ---
    @Transactional(readOnly = true)
    public List<PublicHolidayDto> listHolidays() {
        return holidayRepo.findAllByOrderByDateAsc().stream()
                .map(h -> new PublicHolidayDto(h.getId(), h.getDate(), h.getName(), h.isAppliesToAll(), h.getBrandIds()))
                .toList();
    }

    public PublicHolidayDto createHoliday(PublicHolidayRequest req) {
        PublicHoliday h = new PublicHoliday();
        h.setDate(req.date());
        h.setName(req.name().trim());
        h.setAppliesToAll(req.appliesToAll());
        h.setBrandIds(req.brandIds() != null ? new HashSet<>(req.brandIds()) : new HashSet<>());
        h = holidayRepo.save(h);
        return new PublicHolidayDto(h.getId(), h.getDate(), h.getName(), h.isAppliesToAll(), h.getBrandIds());
    }

    public void deleteHoliday(Long id) {
        holidayRepo.deleteById(id);
    }

    // --- WEEKLY OFF RULES ---
    @Transactional(readOnly = true)
    public List<WeeklyOffRuleDto> listWeeklyOffRules() {
        Map<Long, String> empNames = empRepo.findAll().stream()
                .collect(Collectors.toMap(Employee::getId, Employee::getName));
        return weeklyOffRuleRepo.findAll().stream()
                .sorted(Comparator.comparingLong(WeeklyOffRule::getEmployeeId))
                .map(r -> new WeeklyOffRuleDto(r.getId(), r.getEmployeeId(), empNames.get(r.getEmployeeId()),
                        r.getOffsPerWeek(), r.getPreferredDays(), r.isMandatory()))
                .toList();
    }

    public WeeklyOffRuleDto upsertWeeklyOffRule(WeeklyOffRuleRequest req) {
        Employee e = empRepo.findById(req.employeeId())
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + req.employeeId()));
        WeeklyOffRule r = weeklyOffRuleRepo.findByEmployeeId(req.employeeId()).orElse(new WeeklyOffRule());
        r.setEmployeeId(req.employeeId());
        r.setOffsPerWeek(req.offsPerWeek());
        r.setPreferredDays(req.preferredDays() != null ? new ArrayList<>(req.preferredDays()) : new ArrayList<>());
        r.setMandatory(req.isMandatory());
        r = weeklyOffRuleRepo.save(r);
        return new WeeklyOffRuleDto(r.getId(), r.getEmployeeId(), e.getName(), r.getOffsPerWeek(), r.getPreferredDays(), r.isMandatory());
    }

    // --- TIME OFF ---
    @Transactional(readOnly = true)
    public List<TimeOffDto> listTimeOffs() {
        Map<Long, String> empNames = empRepo.findAll().stream()
                .collect(Collectors.toMap(Employee::getId, Employee::getName));
        return timeOffRepo.findAllByOrderByStartDateAsc().stream()
                .map(t -> new TimeOffDto(t.getId(), t.getEmployeeId(), empNames.get(t.getEmployeeId()),
                        t.getStartDate(), t.getEndDate(), t.getType(), t.getStatus(), t.getReason()))
                .toList();
    }

    public TimeOffDto createTimeOff(TimeOffRequest req) {
        if (req.endDate().isBefore(req.startDate())) {
            throw new IllegalArgumentException("endDate must not be before startDate");
        }
        Employee e = empRepo.findById(req.employeeId())
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + req.employeeId()));
        TimeOff t = new TimeOff();
        t.setEmployeeId(req.employeeId());
        t.setStartDate(req.startDate());
        t.setEndDate(req.endDate());
        t.setType(req.type());
        t.setStatus(req.status());
        t.setReason(req.reason());
        t = timeOffRepo.save(t);
        return new TimeOffDto(t.getId(), t.getEmployeeId(), e.getName(), t.getStartDate(), t.getEndDate(),
                t.getType(), t.getStatus(), t.getReason());
    }

    public void deleteTimeOff(Long id) {
        timeOffRepo.deleteById(id);
    }
}
