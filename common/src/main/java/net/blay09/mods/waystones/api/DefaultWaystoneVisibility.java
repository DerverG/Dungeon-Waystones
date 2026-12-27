package net.blay09.mods.waystones.api;

public enum DefaultWaystoneVisibility {
    ACTIVATION(WaystoneVisibility.ACTIVATION),
    GLOBAL(WaystoneVisibility.GLOBAL),
    @Deprecated
    TEAM(WaystoneVisibility.TEAM),
    PARTY(WaystoneVisibility.PARTY),
    PARTY_AND_ALLIES(WaystoneVisibility.PARTY_AND_ALLIES);

    private final WaystoneVisibility waystoneVisibility;

    DefaultWaystoneVisibility(WaystoneVisibility waystoneVisibility) {
        this.waystoneVisibility = waystoneVisibility;
    }

    public WaystoneVisibility asWaystoneVisibility() {
        return waystoneVisibility;
    }
}
