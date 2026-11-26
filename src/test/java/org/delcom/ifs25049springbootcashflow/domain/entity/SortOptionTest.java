package org.delcom.ifs25049springbootcashflow.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SortOptionTest {

    private List<Transaction> sample() {
        List<Transaction> list = new ArrayList<>();
        list.add(new Transaction(1, 1, "a", 300L, TransactionType.EXPENSE));
        list.add(new Transaction(2, 1, "b", 100L, TransactionType.INCOME));
        list.add(new Transaction(3, 1, "c", 200L, TransactionType.INCOME));
        return list;
    }

    @Test
    void amountAscending() {
        List<Transaction> list = sample();
        list.sort(SortOption.AMOUNT_ASC.comparator());
        assertEquals(100L, list.get(0).getAmount());
        assertEquals(300L, list.get(2).getAmount());
    }

    @Test
    void amountDescending() {
        List<Transaction> list = sample();
        list.sort(SortOption.AMOUNT_DESC.comparator());
        assertEquals(300L, list.get(0).getAmount());
        assertEquals(100L, list.get(2).getAmount());
    }

    @Test
    void incomeFirst() {
        List<Transaction> list = sample();
        list.sort(SortOption.INCOME_FIRST.comparator());
        assertEquals(TransactionType.INCOME, list.get(0).getType());
        assertEquals(TransactionType.EXPENSE, list.get(2).getType());
    }

    @Test
    void expenseFirst() {
        List<Transaction> list = sample();
        list.sort(SortOption.EXPENSE_FIRST.comparator());
        assertEquals(TransactionType.EXPENSE, list.get(0).getType());
        assertEquals(TransactionType.INCOME, list.get(2).getType());
    }

    @Test
    void labelsAreDefined() {
        for (SortOption option : SortOption.values()) {
            assertEquals(false, option.label().isBlank());
        }
    }

    @Test
    void sortsByNewestAndOldest() {
        LocalDateTime older = LocalDateTime.of(2026, 1, 1, 8, 0);
        LocalDateTime newer = LocalDateTime.of(2026, 1, 2, 8, 0);

        List<Transaction> list = new ArrayList<>();
        list.add(new Transaction(1, 1, "Lama", 100L, TransactionType.INCOME, null, older));
        list.add(new Transaction(2, 1, "Baru", 100L, TransactionType.EXPENSE, null, newer));

        list.sort(SortOption.NEWEST_FIRST.comparator());
        assertEquals("Baru", list.get(0).getDescription());

        list.sort(SortOption.OLDEST_FIRST.comparator());
        assertEquals("Lama", list.get(0).getDescription());
    }

    @Test
    void newestFirstBreaksTiesByLargestId() {
        LocalDateTime same = LocalDateTime.of(2026, 1, 1, 8, 0);

        List<Transaction> list = new ArrayList<>();
        list.add(new Transaction(1, 1, "Satu", 100L, TransactionType.INCOME, null, same));
        list.add(new Transaction(2, 1, "Dua", 100L, TransactionType.INCOME, null, same));

        list.sort(SortOption.NEWEST_FIRST.comparator());
        assertEquals(2, list.get(0).getId());

        list.sort(SortOption.OLDEST_FIRST.comparator());
        assertEquals(1, list.get(0).getId());
    }

    @Test
    void labelsAreReadable() {
        assertEquals("Terbaru", SortOption.NEWEST_FIRST.label());
        assertEquals("Terlama", SortOption.OLDEST_FIRST.label());
        assertEquals("Jumlah naik", SortOption.AMOUNT_ASC.label());
        assertEquals("Jumlah turun", SortOption.AMOUNT_DESC.label());
        assertEquals("Pemasukan dulu", SortOption.INCOME_FIRST.label());
        assertEquals("Pengeluaran dulu", SortOption.EXPENSE_FIRST.label());
    }
}
