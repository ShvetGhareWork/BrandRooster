package com.rooster.engine;

import com.rooster.engine.model.RosterInput;
import com.rooster.engine.model.RosterOutput;

public interface RosterGenerator {
    RosterOutput generate(RosterInput input);
}
