package dev.backendstudies.modernjava;

/**
 * Sealed interfaces + pattern matching in switch.
 * The compiler guarantees that the switch covers every case.
 */
public sealed interface DebtEvent {

    record DebtRegistered(String debtId, Money amount) implements DebtEvent {}

    record PaymentReceived(String debtId, Money amount) implements DebtEvent {}

    record DebtCancelled(String debtId, String reason) implements DebtEvent {}

    static String describe(DebtEvent event) {
        return switch (event) {
            case DebtRegistered(var id, var amount) -> "Debt " + id + " registered: " + format(amount);
            case PaymentReceived(var id, var amount) -> "Payment of " + format(amount) + " on debt " + id;
            case DebtCancelled(var id, var reason) -> "Debt " + id + " cancelled: " + reason;
        };
    }

    private static String format(Money money) {
        return money.amount().toPlainString() + " " + money.currency().getCurrencyCode();
    }
}
