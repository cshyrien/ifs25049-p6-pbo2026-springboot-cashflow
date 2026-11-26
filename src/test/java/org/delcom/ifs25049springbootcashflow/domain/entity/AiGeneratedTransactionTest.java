package org.delcom.ifs25049springbootcashflow.domain.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiGeneratedTransactionTest {

    @Test
    void createsValidAiGeneratedTransaction() {
        AiGeneratedTransaction item = new AiGeneratedTransaction("  Gaji bulanan  ", 5000000L, TransactionType.INCOME);

        assertEquals("Gaji bulanan", item.description());
        assertEquals(5000000L, item.amount());
        assertEquals(TransactionType.INCOME, item.type());
    }

    @Test
    void rejectsEmptyOrNullDescription() {
        assertThrows(IllegalArgumentException.class,
                () -> new AiGeneratedTransaction(null, 100L, TransactionType.INCOME));
        assertThrows(IllegalArgumentException.class,
                () -> new AiGeneratedTransaction("   ", 100L, TransactionType.INCOME));
    }

    @Test
    void rejectsNonPositiveAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> new AiGeneratedTransaction("Makan", 0L, TransactionType.EXPENSE));
        assertThrows(IllegalArgumentException.class,
                () -> new AiGeneratedTransaction("Makan", -5L, TransactionType.EXPENSE));
    }

    @Test
    void rejectsNullType() {
        assertThrows(IllegalArgumentException.class,
                () -> new AiGeneratedTransaction("Makan", 100L, null));
    }
}
