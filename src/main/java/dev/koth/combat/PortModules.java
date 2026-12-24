package dev.koth.combat;

import java.util.function.Consumer;

/** Combat modules available in this build. */
final class PortModules {
    private PortModules() {}

    static void registerAll(Consumer<PortModule> register) {
        register.accept(new dev.koth.module.mace.BreachSwap());
        register.accept(new dev.koth.module.mace.KeyWindCharge());
        register.accept(new dev.koth.module.mace.ShieldDrain());
        register.accept(new dev.koth.module.mace.MacePot());
        register.accept(new dev.koth.module.mace.ElytraWindCharge());
        register.accept(new dev.koth.module.mace.PearlWindCharge());
        register.accept(new dev.koth.module.mace.WindChargeAura());
        register.accept(new dev.koth.module.mace.ShortWindCharge());
        register.accept(new dev.koth.module.mace.AutoReMace());
        register.accept(new dev.koth.module.mace.FastPearlCatch());
        register.accept(new dev.koth.module.mace.DiagonalPearlCatch());
        register.accept(new dev.koth.module.mace.WindNoFall());
        register.accept(new dev.koth.module.mace.WindPearlLaunch());
        register.accept(new dev.koth.module.mace.TripleTap());
        register.accept(new dev.koth.module.mace.MacePrediction());
        register.accept(new dev.koth.module.spear.ExtendedReach());
        register.accept(new dev.koth.module.spear.InstantLunge());
        register.accept(new dev.koth.module.spear.SpearMaceDoubleTap());
        register.accept(new dev.koth.module.spear.SpearDamageIndicator());
        register.accept(new dev.koth.module.combat.TotemHit());
        register.accept(new dev.koth.module.combat.NoMissDelay());
        register.accept(new dev.koth.module.combat.AntiAction());
        register.accept(new dev.koth.module.combat.GhostPlace());
        register.accept(new dev.koth.module.combat.HitFlick());
        register.accept(new dev.koth.module.combat.InstantShield());
        register.accept(new dev.koth.module.combat.InstantCrossbow());
        register.accept(new dev.koth.module.combat.AntiBot());
        register.accept(new dev.koth.module.combat.HitFix());
        register.accept(new dev.koth.module.combat.AutoShield());
        register.accept(new dev.koth.module.combat.KillAura());
        register.accept(new dev.koth.module.combat.AutoElytra());
        register.accept(new dev.koth.module.combat.CartAura());
        register.accept(new dev.koth.module.combat.AnchorPlacer());
        register.accept(new dev.koth.module.combat.AnchorExploder());
        register.accept(new dev.koth.module.combat.AutoDrain());
        register.accept(new dev.koth.module.combat.AntiWeb());
        register.accept(new dev.koth.module.combat.XbowCart());
        register.accept(new dev.koth.module.combat.PearlFollow());
        register.accept(new dev.koth.module.combat.DoubleAnchor());
        register.accept(new dev.koth.module.combat.AutoSafeCart());
        register.accept(new dev.koth.module.combat.CobwebPlacer());
        register.accept(new dev.koth.module.combat.AutoAnchor());
        register.accept(new dev.koth.module.combat.AnchorPearlCatch());
        register.accept(new dev.koth.module.combat.CartPearlCatch());
        register.accept(new dev.koth.module.combat.SilentAim());
        register.accept(new dev.koth.module.combat.Triggerbot());
        register.accept(new dev.koth.module.combat.AutoTotem());
        register.accept(new dev.koth.module.combat.AutoCart());
        register.accept(new dev.koth.module.combat.SafeAnchor());
    }
}
