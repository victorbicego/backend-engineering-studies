package dev.backendstudies.modernjava;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Lessons 1.2 and 1.3: each state carries exactly the data that makes sense for it
 * (the lessons call this hierarchy {@code StatusCobranca}), and the switch uses
 * guards and record patterns without a {@code default}.
 */
public sealed interface InvoiceStatus {

    record Open(LocalDate dueDate) implements InvoiceStatus {
        public Open {
            Objects.requireNonNull(dueDate, "dueDate");
        }
    }

    record InNegotiation(int installments, LocalDate nextDueDate) implements InvoiceStatus {
        public InNegotiation {
            if (installments < 1) {
                throw new IllegalArgumentException("installments must be at least 1");
            }
            Objects.requireNonNull(nextDueDate, "nextDueDate");
        }
    }

    record Paid(LocalDate paymentDate, Money amountPaid) implements InvoiceStatus {
        public Paid {
            Objects.requireNonNull(paymentDate, "paymentDate");
            Objects.requireNonNull(amountPaid, "amountPaid");
        }
    }

    record Cancelled(String reason) implements InvoiceStatus {
        public Cancelled {
            Objects.requireNonNull(reason, "reason");
        }
    }

    static String describe(InvoiceStatus status, Clock clock) {
        return switch (status) {
            case Open(var due) when due.isBefore(LocalDate.now(clock)) -> "Overdue since " + due;
            case Open(var due) -> "Due on " + due;
            case InNegotiation(var installments, var _) -> "Agreement in " + installments + " installments";
            case Paid(var date, var _) -> "Paid on " + date;
            case Cancelled(var reason) -> "Cancelled: " + reason;
        };
    }
}
