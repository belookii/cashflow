package com.promoit.cashflow.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void parsesCommaAsDecimalSeparator() {
        assertEquals(Money.parse("1500.5"), Money.parse("1 500,50"));
    }

    @Test
    void rejectsNegativeAndNonNumericValues() {
        assertThrows(IllegalArgumentException.class, () -> Money.parse("-5"));
        assertThrows(IllegalArgumentException.class, () -> Money.parse("abc"));
        assertThrows(IllegalArgumentException.class, () -> Money.parse(""));
    }

    @Test
    void rejectsValuesThatRoundToZero() {
        assertThrows(IllegalArgumentException.class, () -> Money.parse("0.004"));
    }

    @Test
    void formatsWithGroupingAndTwoDecimals() {
        assertEquals("63,000.00", Money.format(Money.parse("63000")));
    }
}
