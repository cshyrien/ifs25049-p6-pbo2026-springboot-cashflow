package org.delcom.ifs25049springbootcashflow.domain.entity;

/**
 * Filter tipe transaksi untuk daftar yang ditampilkan di UI.
 */
public enum TransactionTypeFilter {
    /** Tampilkan semua transaksi. */
    ALL("Semua tipe"),

    /** Hanya pemasukan. */
    INCOME("Pemasukan"),

    /** Hanya pengeluaran. */
    EXPENSE("Pengeluaran");

    private final String label;

    TransactionTypeFilter(String label) {
        this.label = label;
    }

    /** Label yang ditampilkan ke pengguna. */
    public String label() {
        return label;
    }

    /** Apakah transaksi lolos filter ini. */
    public boolean matches(Transaction transaction) {
        return switch (this) {
            case ALL -> true;
            case INCOME -> transaction.isIncome();
            case EXPENSE -> transaction.isExpense();
        };
    }
}
