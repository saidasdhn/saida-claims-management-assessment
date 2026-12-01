package com.saida.claims.claims;

import java.util.Currency;

public enum Market {
    MALAYSIA("MYR"),
    SINGAPORE("SGD"),
    THAILAND("THB"),
    INDONESIA("IDR"),
    PHILIPPINES("PHP"),
    VIETNAM("VND");

    private final Currency currency;

    Market(String currencyCode) {
        this.currency = Currency.getInstance(currencyCode);
    }

    public Currency currency() {
        return currency;
    }
}
