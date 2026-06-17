package com.wenting.agent.agentscope.cli;

public enum UiMode {
    JLINE("jline"),
    TAMBOUI("tamboui");

    private final String cliValue;

    UiMode(String cliValue) {
        this.cliValue = cliValue;
    }

    public String cliValue() {
        return cliValue;
    }

    public static UiMode parse(String value) {
        for (UiMode uiMode : values()) {
            if (uiMode.cliValue.equalsIgnoreCase(value)) {
                return uiMode;
            }
        }
        throw new IllegalArgumentException("Unknown UI mode: " + value + ". Expected: jline or tamboui");
    }
}
