package dev.statstrack.model;

public final class Enums {
    private Enums() {}
    /** SDMX-style frequency codes: D daily, W weekly, M monthly, Q quarterly, A annual, E event/one-off. */
    public enum Periodicity { D, W, M, Q, A, E }
    /** GRID: indicators x categories. RECORDS: free rows, one record per row with typed fields. */
    public enum Shape { GRID, RECORDS }
    public enum DataType { NUMBER, TEXT, DATE }
    public enum VersionStatus { DRAFT, PUBLISHED }
    /** How a row consolidates up the entity tree. FORMULA recomputes its formula columns over the aggregates. */
    public enum Aggregation { SUM, AVG, MIN, MAX, NONE }
    public enum AssignMode { SELF, DESCENDANTS }
    public enum PeriodStatus { OPEN, CLOSED }
    public enum SubmissionStatus { DRAFT, SUBMITTED, APPROVED, RETURNED }
}
