package org.ae2ts.ae2ts.meinterface;

record TimeInterfaceProductionRate(long cost, int yield) {
    private static final TimeInterfaceProductionRate TIME = new TimeInterfaceProductionRate(30_000, 1000);
    private static final TimeInterfaceProductionRate CATCHUP = new TimeInterfaceProductionRate(300_000, 100_000);
    private static final TimeInterfaceProductionRate SURPASS = new TimeInterfaceProductionRate(1_000_000, 5_000_000);

    static TimeInterfaceProductionRate forHost(TimeTechInterfaceHost host) {
        return switch (host.timeLogic().units()) {
            case 2048 -> TIME;
            case 4096 -> CATCHUP;
            case 8192 -> SURPASS;
            default -> null;
        };
    }
}
