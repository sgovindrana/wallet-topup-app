package com.govind.wallet.enums;

public enum BillType {
    MOBILE_RECHARGE("Mobile recharge"),
    ELECTRICITY("Electricity bill"),
    DTH("DTH recharge"),
    BROADBAND("Broadband bill");

    private final String label;

    BillType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
