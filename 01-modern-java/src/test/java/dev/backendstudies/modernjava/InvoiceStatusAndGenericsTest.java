package dev.backendstudies.modernjava;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InvoiceStatusAndGenericsTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-23T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void describesEveryStatusWithGuardAndRecordPatterns() {
        assertThat(InvoiceStatus.describe(new InvoiceStatus.Open(LocalDate.parse("2026-11-01")), CLOCK))
                .isEqualTo("Overdue since 2026-11-01");
        assertThat(InvoiceStatus.describe(new InvoiceStatus.Open(LocalDate.parse("2026-12-01")), CLOCK))
                .isEqualTo("Due on 2026-12-01");
        assertThat(InvoiceStatus.describe(new InvoiceStatus.InNegotiation(6, LocalDate.parse("2026-12-01")), CLOCK))
                .isEqualTo("Agreement in 6 installments");
        assertThat(InvoiceStatus.describe(
                        new InvoiceStatus.Paid(LocalDate.parse("2026-11-20"), Money.of("10", "EUR")), CLOCK))
                .isEqualTo("Paid on 2026-11-20");
        assertThat(InvoiceStatus.describe(new InvoiceStatus.Cancelled("time-barred"), CLOCK))
                .isEqualTo("Cancelled: time-barred");
    }

    @Test
    void invalidStatesCannotBeCreated() {
        assertThatThrownBy(() -> new InvoiceStatus.Paid(null, Money.of("10", "EUR")))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new InvoiceStatus.InNegotiation(0, LocalDate.parse("2026-12-01")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void mapsSuccessAndKeepsFailure() {
        Result<Integer> ok = new Result.Success<>(21);
        Result<Integer> failed = new Result.Failure<>("not found");
        assertThat(ok.map(n -> n * 2)).isEqualTo(new Result.Success<>(42));
        assertThat(failed.map(n -> n * 2)).isEqualTo(new Result.Failure<>("not found"));
    }

    @Test
    void largestAcceptsSubtypesAndComparablesOfSupertypes() {
        List<Integer> integers = List.of(3, 9, 4);
        Number biggest = Pecs.<Integer>largest(integers);
        assertThat(biggest).isEqualTo(9);
    }

    @Test
    void copyIntoAcceptsSupertypeDestinations() {
        List<Object> destination = new ArrayList<>();
        Pecs.copyInto(List.of("a", "b"), destination);
        assertThat(destination).containsExactly("a", "b");
    }
}
