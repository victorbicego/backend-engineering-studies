package dev.backendstudies.modernjava;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void normalisesScaleByCurrency() {
        assertThat(Money.of("10", "EUR").amount()).hasToString("10.00");
        assertThat(Money.of("10", "JPY").amount()).hasToString("10");
    }

    @Test
    void addsAmountsInTheSameCurrency() {
        var total = Money.of("10.10", "EUR").plus(Money.of("0.20", "EUR"));
        assertThat(total).isEqualTo(Money.of("10.30", "EUR"));
    }

    @Test
    void sameValueWithDifferentScaleIsEqual() {
        var a = Money.of("10.5", "EUR");
        var b = Money.of("10.50", "EUR");
        assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
    }

    @Test
    void hasReadableToString() {
        assertThat(Money.of("10.5", "EUR")).hasToString("Money[amount=10.50, currency=EUR]");
    }

    @Test
    void subtractsWhenTheResultIsNotNegative() {
        assertThat(Money.of("7.50", "CHF").minus(Money.of("5.00", "CHF"))).isEqualTo(Money.of("2.50", "CHF"));
    }

    @Test
    void rejectsSubtractionThatWouldGoNegative() {
        assertThatThrownBy(() -> Money.of("5.00", "CHF").minus(Money.of("7.50", "CHF")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("negative");
    }

    @Test
    void rejectsNegativeAmounts() {
        assertThatThrownBy(() -> Money.of("-0.01", "EUR"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Negative");
    }

    @Test
    void rejectsMoreDecimalsThanTheCurrencyAllows() {
        assertThatThrownBy(() -> Money.of("10.005", "EUR")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Money.of("10.5", "JPY")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsPseudoCurrencies() {
        assertThatThrownBy(() -> Money.of("10", "XXX"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("pseudo-currency");
    }

    @Test
    void multipliesRoundingHalfEven() {
        assertThat(Money.of("10.00", "EUR").times(new BigDecimal("0.035"))).isEqualTo(Money.of("0.35", "EUR"));
        assertThat(Money.of("0.50", "EUR").times(new BigDecimal("0.05"))).isEqualTo(Money.of("0.02", "EUR"));
        assertThat(Money.of("0.70", "EUR").times(new BigDecimal("0.05"))).isEqualTo(Money.of("0.04", "EUR"));
    }

    @Test
    void rejectsDifferentCurrencies() {
        assertThatThrownBy(() -> Money.of("1", "EUR").plus(Money.of("1", "CHF")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Different currencies");
    }

    @Test
    void rejectsNulls() {
        assertThatThrownBy(() -> new Money(null, java.util.Currency.getInstance("EUR")))
                .isInstanceOf(NullPointerException.class);
    }
}
