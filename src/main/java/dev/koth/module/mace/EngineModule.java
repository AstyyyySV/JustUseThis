package dev.koth.module.mace;

/** No combat engine in this build: nothing else swaps the hotbar or takes over hits. */
public final class EngineModule {
    private EngineModule() {}
    public static boolean engineSwapping() { return false; }
    public static boolean autoMaceHits(double fallDistance) { return false; }
}
