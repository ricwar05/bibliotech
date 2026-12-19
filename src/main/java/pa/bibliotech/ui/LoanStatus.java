package pa.bibliotech.ui;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import pa.bibliotech.domain.Loan;

/** Estado legible de un préstamo activo, con la variante de color para su etiqueta. */
public record LoanStatus(String text, String variant, long sortKey) {
    private static final int SOON_DAYS = 3;

    public Theme.Chip chip() {
        return new Theme.Chip(text, variant);
    }

    public static LoanStatus of(Loan loan, LocalDate today) {
        long days = ChronoUnit.DAYS.between(today, loan.getDueDate());
        if (days < 0) {
            long late = -days;
            return new LoanStatus("Vencido · " + late + (late == 1 ? " día" : " días"), "danger", days);
        }
        if (days == 0) {
            return new LoanStatus("Vence hoy", "warn", days);
        }
        if (days <= SOON_DAYS) {
            return new LoanStatus("Vence en " + days + (days == 1 ? " día" : " días"), "warn", days);
        }
        return new LoanStatus("Al día", "ok", days);
    }
}
