package com.theoslms.app.core.business;

import java.util.Locale;

/**
 * Regras puras de validação de cupom usadas pelo repositório Kotlin.
 * O banco continua sendo a fonte da verdade; esta classe Java apenas avalia
 * validade, limites e o tipo de desconto sem depender do Android SDK.
 */
public final class CouponValidator {
    public static final class CouponResult {
        public final boolean valid;
        public final int discountPercent;
        public final int discountCents;
        public final String message;

        public CouponResult(boolean valid, int discountPercent, int discountCents, String message) {
            this.valid = valid;
            this.discountPercent = discountPercent;
            this.discountCents = discountCents;
            this.message = message;
        }
    }

    private CouponValidator() {}

    /** Compatibilidade com os acessos rápidos do modo demo. */
    public static CouponResult validate(String rawCode) {
        String code = rawCode == null ? "" : rawCode.trim().toUpperCase(Locale.ROOT);
        switch (code) {
            case "BEREANO20": return new CouponResult(true, 20, 0, "Cupom de 20% aplicado");
            case "TEOLOGIA10": return new CouponResult(true, 10, 0, "Cupom de 10% aplicado");
            case "BOLSA100": return new CouponResult(true, 100, 0, "Bolsa integral aplicada");
            case "": return new CouponResult(false, 0, 0, "Digite um cupom");
            default: return new CouponResult(false, 0, 0, "Cupom inválido ou expirado");
        }
    }

    public static CouponResult validateStoredCoupon(
            boolean active,
            long validUntil,
            int usedCount,
            int maxUses,
            String discountType,
            int value,
            long now
    ) {
        if (!active) return new CouponResult(false, 0, 0, "Cupom inativo");
        if (validUntil < now) return new CouponResult(false, 0, 0, "Cupom expirado");
        if (maxUses > 0 && usedCount >= maxUses) return new CouponResult(false, 0, 0, "Limite de utilizações atingido");
        if (value <= 0) return new CouponResult(false, 0, 0, "Valor de desconto inválido");
        if ("PERCENTAGE".equalsIgnoreCase(discountType)) {
            int safe = Math.max(0, Math.min(100, value));
            return new CouponResult(true, safe, 0, "Cupom de " + safe + "% aplicado");
        }
        if ("FIXED".equalsIgnoreCase(discountType)) {
            return new CouponResult(true, 0, value, "Desconto fixo aplicado");
        }
        return new CouponResult(false, 0, 0, "Tipo de cupom não suportado");
    }
}
