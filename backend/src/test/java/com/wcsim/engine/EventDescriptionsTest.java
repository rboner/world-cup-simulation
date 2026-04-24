package com.wcsim.engine;

import com.wcsim.domain.enums.EventType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EventDescriptionsTest {

    @Test
    void goalWithAssistIncludesBothNames() {
        String s = EventDescriptions.describe(EventType.GOAL, "Vini Jr.", "Rodrygo");
        assertThat(s).contains("Vini Jr.").contains("Rodrygo");
    }

    @Test
    void goalWithoutAssistOmitsAssistClause() {
        String s = EventDescriptions.describe(EventType.GOAL, "Mbappé", null);
        assertThat(s).contains("Mbappé");
        assertThat(s).doesNotContain("null");
        assertThat(s.toLowerCase()).doesNotContain("assist");
    }

    @Test
    void yellowCardMentionsPlayerName() {
        String s = EventDescriptions.describe(EventType.YELLOW, "Casemiro", null);
        assertThat(s).contains("Casemiro");
        assertThat(s.toLowerCase()).containsAnyOf("yellow", "booked", "caution");
    }

    @Test
    void substitutionMentionsBothNames() {
        String s = EventDescriptions.describe(EventType.SUB, "Off Player", "On Player");
        assertThat(s).contains("Off Player").contains("On Player");
    }

    @Test
    void kickoffHalftimeFulltimeAreStructural() {
        assertThat(EventDescriptions.describe(EventType.KICKOFF, null, null)).containsIgnoringCase("kick");
        assertThat(EventDescriptions.describe(EventType.HALFTIME, null, null)).containsIgnoringCase("half");
        assertThat(EventDescriptions.describe(EventType.FULLTIME, null, null)).containsIgnoringCase("full");
    }

    @Test
    void unknownEventTypeReturnsNonBlankFallback() {
        for (EventType t : EventType.values()) {
            String s = EventDescriptions.describe(t, "Some Player", null);
            assertThat(s).as(t.name()).isNotBlank();
        }
    }
}
