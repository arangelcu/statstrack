package dev.statstrack;

import static org.junit.jupiter.api.Assertions.*;

import dev.statstrack.model.FormulaEvaluator;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FormulaEvaluatorTest {
    private static BigDecimal bd(String s) { return new BigDecimal(s); }

    @Test
    void computesPercentage() {
        var r = FormulaEvaluator.evaluate("[REAL] / [PLAN] * 100", Map.of("REAL", bd("45"), "PLAN", bd("60")));
        assertEquals(0, r.compareTo(bd("75")));
    }

    @Test
    void respectsPrecedenceAndParentheses() {
        assertEquals(0, FormulaEvaluator.evaluate("2 + 3 * 4", Map.of()).compareTo(bd("14")));
        assertEquals(0, FormulaEvaluator.evaluate("(2 + 3) * -4", Map.of()).compareTo(bd("-20")));
    }

    @Test
    void missingOrZeroDivisorGivesNull() {
        assertNull(FormulaEvaluator.evaluate("[A] + 1", Map.of()));
        assertNull(FormulaEvaluator.evaluate("1 / [B]", Map.of("B", BigDecimal.ZERO)));
    }

    @Test
    void validateRejectsUnknownColumnsAndGarbage() {
        assertThrows(IllegalArgumentException.class, () -> FormulaEvaluator.validate("[X] + 1", Set.of("A")));
        assertThrows(IllegalArgumentException.class, () -> FormulaEvaluator.validate("1 + * 2", Set.of()));
        assertDoesNotThrow(() -> FormulaEvaluator.validate("[A] * 2", Set.of("A")));
    }
}
