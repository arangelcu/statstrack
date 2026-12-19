package dev.statstrack.model;

import dev.statstrack.model.Enums.Periodicity;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/** Splits a date range into the periods of a given periodicity (daily, ISO weekly, monthly, quarterly, annual). */
public final class PeriodGenerator {
    public record Slot(String label, LocalDate start, LocalDate end) {}

    private PeriodGenerator() {}

    /** Every slot that overlaps [from, to]. */
    public static List<Slot> generate(Periodicity p, LocalDate from, LocalDate to) {
        if (p == Periodicity.E) throw new IllegalArgumentException("Event models have no calendar");
        if (to.isBefore(from)) throw new IllegalArgumentException("Range is reversed");
        if (from.plusYears(5).isBefore(to)) throw new IllegalArgumentException("Range too long");
        List<Slot> out = new ArrayList<>();
        LocalDate cursor = startOf(p, from);
        while (!cursor.isAfter(to)) {
            LocalDate next = next(p, cursor);
            out.add(new Slot(label(p, cursor), cursor, next.minusDays(1)));
            cursor = next;
        }
        return out;
    }

    private static LocalDate startOf(Periodicity p, LocalDate d) {
        return switch (p) {
            case D -> d;
            case W -> d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case M -> d.withDayOfMonth(1);
            case Q -> d.withDayOfMonth(1).withMonth((d.getMonthValue() - 1) / 3 * 3 + 1);
            case A -> d.withDayOfYear(1);
            case E -> throw new IllegalArgumentException();
        };
    }

    private static LocalDate next(Periodicity p, LocalDate start) {
        return switch (p) {
            case D -> start.plusDays(1);
            case W -> start.plusWeeks(1);
            case M -> start.plusMonths(1);
            case Q -> start.plusMonths(3);
            case A -> start.plusYears(1);
            case E -> throw new IllegalArgumentException();
        };
    }

    private static String label(Periodicity p, LocalDate start) {
        return switch (p) {
            case D -> start.toString();
            case W -> "%d-W%02d".formatted(start.get(IsoFields.WEEK_BASED_YEAR), start.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
            case M -> "%d-%02d".formatted(start.getYear(), start.getMonthValue());
            case Q -> "%d-Q%d".formatted(start.getYear(), start.get(IsoFields.QUARTER_OF_YEAR));
            case A -> String.valueOf(start.getYear());
            case E -> throw new IllegalArgumentException();
        };
    }
}
