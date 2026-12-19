package dev.statstrack;

import static org.junit.jupiter.api.Assertions.*;

import dev.statstrack.model.Enums.Periodicity;
import dev.statstrack.model.PeriodGenerator;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class PeriodGeneratorTest {
    @Test
    void daily() {
        var s = PeriodGenerator.generate(Periodicity.D, LocalDate.of(2026, 2, 27), LocalDate.of(2026, 3, 2));
        assertEquals(4, s.size());
        assertEquals("2026-02-28", s.get(1).label());
        assertEquals(s.get(1).start(), s.get(1).end());
    }

    @Test
    void monthlyCoversPartialMonthsAndLeapYear() {
        var s = PeriodGenerator.generate(Periodicity.M, LocalDate.of(2028, 1, 15), LocalDate.of(2028, 3, 1));
        assertEquals(3, s.size());
        assertEquals("2028-01", s.get(0).label());
        assertEquals(LocalDate.of(2028, 2, 29), s.get(1).end());
    }

    @Test
    void weeklyStartsOnMondayWithIsoYear() {
        var s = PeriodGenerator.generate(Periodicity.W, LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 4));
        assertEquals("2026-W53", s.get(0).label());
        assertEquals(LocalDate.of(2026, 12, 28), s.get(0).start());
        assertEquals("2027-W01", s.get(1).label());
    }

    @Test
    void quarterlyAndAnnual() {
        assertEquals("2026-Q4", PeriodGenerator.generate(Periodicity.Q, LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 5)).get(0).label());
        assertEquals("2026", PeriodGenerator.generate(Periodicity.A, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 1)).get(0).label());
    }

    @Test
    void eventModelsAndBadRangesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> PeriodGenerator.generate(Periodicity.E, LocalDate.now(), LocalDate.now()));
        assertThrows(IllegalArgumentException.class, () -> PeriodGenerator.generate(Periodicity.D, LocalDate.of(2026, 2, 2), LocalDate.of(2026, 2, 1)));
    }
}
