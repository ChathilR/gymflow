package com.gymflow.model;

/**
 * Holder for small enums used across the domain model.
 * Each enum is a public nested type, e.g. {@code Enums.Role}.
 */
public final class Enums {

    private Enums() {
    }

    /** ADMIN: everything. STAFF: front desk. VIEWER: read-only (e.g. a public demo login). */
    public enum Role {
        ADMIN, STAFF, VIEWER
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
