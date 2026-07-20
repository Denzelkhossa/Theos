package com.theoslms.app.core.business;

public final class FinancialCalculator {
    private FinancialCalculator() {}

    public static int applyPercentageDiscount(int amountCents, int percentage) {
        int safePercentage = Math.max(0, Math.min(100, percentage));
        return Math.max(0, amountCents - Math.round(amountCents * (safePercentage / 100f)));
    }

    public static int installmentValue(int amountCents, int installments, double monthlyInterestPercent) {
        int count = Math.max(1, installments);
        if (monthlyInterestPercent <= 0) return (int) Math.ceil(amountCents / (double) count);
        double rate = monthlyInterestPercent / 100.0;
        double factor = Math.pow(1 + rate, count);
        double installment = amountCents * ((rate * factor) / (factor - 1));
        return (int) Math.ceil(installment);
    }

    public static int platformFee(int amountCents, double feePercent) {
        return Math.max(0, (int) Math.round(amountCents * Math.max(0, feePercent) / 100.0));
    }
}
