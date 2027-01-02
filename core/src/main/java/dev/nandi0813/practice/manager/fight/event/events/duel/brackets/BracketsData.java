package dev.nandi0813.practice.manager.fight.event.events.duel.brackets;

import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.manager.fight.event.events.duel.interfaces.DuelEventData;

public class BracketsData extends DuelEventData {

    public BracketsData() {
        super(EventType.BRACKETS);
    }
}
