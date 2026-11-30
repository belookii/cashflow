package com.promoit.cashflow.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ReportFilterTest {

    @Test
    void matchesByPeriodAndCategories() {
        Transaction transaction = new Transaction(TransactionType.EXPENSE, "Еда", Money.parse("300"),
                LocalDate.of(2026, 11, 15), "");
        ReportFilter filter = new ReportFilter(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30),
                Set.of(TransactionType.EXPENSE), Set.of("Еда", "Такси"));

        assertTrue(filter.matches(transaction));
    }

    @Test
    void doesNotMatchOutsidePeriodOrCategory() {
        Transaction transaction = new Transaction(TransactionType.EXPENSE, "Еда", Money.parse("300"),
                LocalDate.of(2026, 10, 15), "");
        ReportFilter filter = new ReportFilter(LocalDate.of(2026, 11, 1), null, Set.of(), Set.of("Такси"));

        assertFalse(filter.matches(transaction));
    }

    @Test
    void rejectsInvertedPeriod() {
        assertThrows(IllegalArgumentException.class, () -> new ReportFilter(
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 11, 1), Set.of(), Set.of()));
    }
}
