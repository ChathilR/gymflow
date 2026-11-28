package com.gymflow.model;

/**
 * Holder for small enums used across the domain model.
 * Each enum is a public nested type, e.g. {@code Enums.Role}.
 */
public final class Enums {

    private Enums() {
    }

    public enum Role {
        ADMIN, STAFF
    }

    public enum Gender {
        MALE, FEMALE, OTHER
    }

    public enum MemberStatus {
        ACTIVE, INACTIVE
    }

    public enum SubscriptionStatus {
        ACTIVE, UPCOMING, EXPIRED, CANCELLED
    }

    public enum PaymentStatus {
        PAID, PARTIAL, UNPAID
    }

    /** How the money was received at the front desk. The system only records it. */
    public enum PaymentMethod {
        CASH, CARD, BANK_TRANSFER, ONLINE, OTHER
    }
}
