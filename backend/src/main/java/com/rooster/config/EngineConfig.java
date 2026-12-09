package com.rooster.config;

import com.rooster.engine.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EngineConfig {

    @Bean
    public DemandCalculator demandCalculator() {
        return new DemandCalculator();
    }

    @Bean
    public SuggestionEngine suggestionEngine() {
        return new SuggestionEngine();
    }

    @Bean
    public RosterValidator rosterValidator(SuggestionEngine suggestionEngine) {
        return new RosterValidator(suggestionEngine);
    }

    @Bean
    public RosterGenerator rosterGenerator() {
        return new DefaultRosterGenerator();
    }
}
