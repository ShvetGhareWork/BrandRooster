package com.rooster.engine;

import com.rooster.engine.model.CalendarType;
import com.rooster.engine.model.RosterInput;
import com.rooster.engine.model.RosterInput.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

public class DemandCalculator {

    public boolean isHolidayForBrand(Long brandId, LocalDate date, List<EngineHoliday> holidays) {
        for (EngineHoliday holiday : holidays) {
            if (holiday.date().equals(date)) {
                if (holiday.appliesToAll() || holiday.brandIds().contains(brandId)) {
                    return true;
                }
            }
        }
        return false;
    }

    public CalendarType effectiveCalendar(EngineProcess process, EngineBrand brand) {
        return process.calendarType() != null ? process.calendarType() : brand.calendarType();
    }

    public boolean isProcessOperating(EngineProcess process, EngineBrand brand, LocalDate date, List<EngineHoliday> holidays) {
        CalendarType cal = effectiveCalendar(process, brand);
        return switch (cal) {
            case ALL_365 -> true;
            case DAILY_EXCEPT_HOLIDAYS -> !isHolidayForBrand(brand.id(), date, holidays);
            case SUNDAYS_AND_HOLIDAYS_OFF ->
                    date.getDayOfWeek() != DayOfWeek.SUNDAY && !isHolidayForBrand(brand.id(), date, holidays);
        };
    }

    public Map<Long, Map<LocalDate, Integer>> calculateDemand(RosterInput input) {
        YearMonth ym = YearMonth.of(input.year(), input.month());
        int daysInMonth = ym.lengthOfMonth();

        Map<Long, EngineBrand> brandMap = new HashMap<>();
        for (EngineBrand b : input.brands()) {
            brandMap.put(b.id(), b);
        }

        Map<Long, List<EngineDayRule>> rulesByProcess = new HashMap<>();
        for (EngineDayRule r : input.dayRules()) {
            rulesByProcess.computeIfAbsent(r.processId(), k -> new ArrayList<>()).add(r);
        }

        Map<Long, Map<LocalDate, Integer>> demand = new LinkedHashMap<>();
        for (EngineProcess process : input.processes()) {
            EngineBrand brand = brandMap.get(process.brandId());
            if (brand == null) continue;

            Map<LocalDate, Integer> dailyDemand = new LinkedHashMap<>();
            List<EngineDayRule> rules = rulesByProcess.getOrDefault(process.id(), List.of());

            for (int day = 1; day <= daysInMonth; day++) {
                LocalDate date = ym.atDay(day);
                if (!isProcessOperating(process, brand, date, input.holidays())) {
                    dailyDemand.put(date, 0);
                    continue;
                }

                Integer specific = null;
                Integer weekday = null;
                for (EngineDayRule rule : rules) {
                    if (rule.specificDate() != null && rule.specificDate().equals(date)) {
                        specific = rule.minStaff();
                    } else if (rule.specificDate() == null && rule.weekday() != null && rule.weekday() == date.getDayOfWeek()) {
                        weekday = rule.minStaff();
                    }
                }
                int required = specific != null ? specific : (weekday != null ? weekday : process.defaultMinStaff());
                dailyDemand.put(date, required);
            }
            demand.put(process.id(), dailyDemand);
        }
        return demand;
    }
}
