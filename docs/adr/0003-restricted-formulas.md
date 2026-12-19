# ADR 0003: Restricted formula language, no `eval`

**Status:** accepted

Computed columns (`[REAL] / [PLAN] * 100`) are evaluated by a ~100-line recursive-descent evaluator supporting `+ - * /`, parentheses, numbers and `[COLUMN]` references. Formulas are validated when the model structure is saved. Missing operands or division by zero yield an empty cell. Consolidation recomputes formula columns over the aggregated values (a compliance percentage of sums, not a sum of percentages).
