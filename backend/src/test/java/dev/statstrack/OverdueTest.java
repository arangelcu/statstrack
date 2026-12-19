package dev.statstrack;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.statstrack.model.Enums.SubmissionStatus;
import dev.statstrack.model.Period;
import dev.statstrack.stats.StatsService;
import java.lang.reflect.Method;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class OverdueTest {
    private static boolean overdue(LocalDate end, SubmissionStatus st) throws Exception {
        Period p = new Period();
        ReflectionTestUtils.setField(p, "endDate", end);
        Method m = StatsService.class.getDeclaredMethod("isOverdue", Period.class, SubmissionStatus.class);
        m.setAccessible(true);
        return (boolean) m.invoke(null, p, st);
    }

    @Test
    void pastPeriodWithoutSubmissionIsOverdue() throws Exception {
        LocalDate past = LocalDate.now().minusDays(2);
        assertTrue(overdue(past, null));
        assertTrue(overdue(past, SubmissionStatus.DRAFT));
        assertTrue(overdue(past, SubmissionStatus.RETURNED));
        assertFalse(overdue(past, SubmissionStatus.SUBMITTED));
        assertFalse(overdue(past, SubmissionStatus.APPROVED));
    }

    @Test
    void currentOrEventPeriodsAreNotOverdue() throws Exception {
        assertFalse(overdue(LocalDate.now(), null));
        assertFalse(overdue(LocalDate.now().plusDays(3), null));
        assertFalse(overdue(null, null));
    }
}
