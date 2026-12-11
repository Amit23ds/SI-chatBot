package com.smartinvest.chatBot.common.exception;

public class InvestmentNotFoundException extends RuntimeException {

    public InvestmentNotFoundException(String id) {
        super("Investment opportunity not found: " + id);
    }
}