package com.hexvane.balancedstamina;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

public class BalancedStaminaConfig {
    // Codec definition for serialization/deserialization
    public static final BuilderCodec<BalancedStaminaConfig> CODEC = BuilderCodec.builder(BalancedStaminaConfig.class, BalancedStaminaConfig::new)
        .append(new KeyedCodec<Double>("StaminaDrainMultiplier", Codec.DOUBLE),
                (config, multiplier) -> config.staminaDrainMultiplier = multiplier, // Setter
                (config) -> config.staminaDrainMultiplier)                          // Getter
        .add()
        .build();

    // Configuration variable with default value (0.5 = 50% drain, so 50% reduction)
    private double staminaDrainMultiplier = 0.5;

    public BalancedStaminaConfig() {
    }

    public double getStaminaDrainMultiplier() {
        return this.staminaDrainMultiplier;
    }
}
