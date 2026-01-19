package com.hexvane.balancedstamina;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatsSystems;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import it.unimi.dsi.fastutil.objects.Object2FloatMap;
import it.unimi.dsi.fastutil.objects.Object2FloatOpenHashMap;
import java.util.Set;
import javax.annotation.Nonnull;

public class BalancedStaminaSystem extends EntityTickingSystem<EntityStore> implements EntityStatsSystems.StatModifyingSystem {
    private ComponentType<EntityStore, Player> playerComponentType;
    private ComponentType<EntityStore, EntityStatMap> entityStatMapComponentType;
    private ComponentType<EntityStore, MovementStatesComponent> movementStatesComponentType;
    private Query<EntityStore> query;
    private final Set<Dependency<EntityStore>> dependencies;
    
    // Track previous stamina values per entity
    private final Object2FloatMap<Ref<EntityStore>> previousStamina = new Object2FloatOpenHashMap<>();
    
    private final BalancedStaminaPlugin plugin;
    private final int staminaIndex;

    public BalancedStaminaSystem(BalancedStaminaPlugin plugin) {
        this.plugin = plugin;
        this.dependencies = Set.of(
            new SystemDependency<>(Order.AFTER, EntityStatsModule.PlayerRegenerateStatsSystem.class)
        );
        this.staminaIndex = DefaultEntityStatTypes.getStamina();
    }

    private void ensureComponentTypesInitialized() {
        if (this.query == null) {
            this.playerComponentType = Player.getComponentType();
            this.entityStatMapComponentType = EntityStatMap.getComponentType();
            this.movementStatesComponentType = MovementStatesComponent.getComponentType();
            
            if (this.playerComponentType == null || this.entityStatMapComponentType == null || this.movementStatesComponentType == null) {
                throw new IllegalStateException(String.format(
                    "Component types not available yet: player=%s, entityStatMap=%s, movementStates=%s",
                    this.playerComponentType != null,
                    this.entityStatMapComponentType != null,
                    this.movementStatesComponentType != null
                ));
            }
            
            this.query = Query.and(this.playerComponentType, this.entityStatMapComponentType, this.movementStatesComponentType);
            
            if (this.query == null) {
                throw new IllegalStateException("Query.and() returned null");
            }
        }
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        ensureComponentTypesInitialized();
        return this.query;
    }

    @Nonnull
    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return this.dependencies;
    }

    @Override
    public void tick(
        float dt,
        int index,
        @Nonnull ArchetypeChunk<EntityStore> archetypeChunk,
        @Nonnull Store<EntityStore> store,
        @Nonnull CommandBuffer<EntityStore> commandBuffer
    ) {
        ensureComponentTypesInitialized();
        Ref<EntityStore> ref = archetypeChunk.getReferenceTo(index);
        EntityStatMap statMap = archetypeChunk.getComponent(index, this.entityStatMapComponentType);
        MovementStatesComponent movementStates = archetypeChunk.getComponent(index, this.movementStatesComponentType);

        if (statMap == null || movementStates == null) {
            return;
        }

        // Get current stamina value
        var staminaValue = statMap.get(this.staminaIndex);
        if (staminaValue == null) {
            return;
        }

        float currentStamina = staminaValue.get();
        float minStamina = staminaValue.getMin();
        
        // Get previous stamina value (or use current if first tick)
        float previousStaminaValue = this.previousStamina.getFloat(ref);
        
        // Check if sprinting first (before updating previousStamina)
        if (!movementStates.getMovementStates().sprinting) {
            // Clear tracking when not sprinting
            this.previousStamina.put(ref, currentStamina);
            return;
        }
        
        // Calculate drain amount (positive means stamina was drained)
        // Do this BEFORE updating previousStamina to get accurate drain calculation
        float drainAmount = previousStaminaValue - currentStamina;
        
        // CRITICAL FIX: Use a fixed threshold above minimum
        // If stamina is below this threshold, we should NEVER restore it, allowing sprinting to stop immediately.
        // This threshold should be small enough that it won't interfere with normal gameplay,
        // but large enough to account for regeneration and prevent indefinite sprinting near minimum.
        float minStaminaThreshold = minStamina + 10.0F;
        
        // Don't restore stamina if EITHER current OR previous stamina is at or below the threshold
        // This prevents players from continuing to sprint after running out of stamina.
        // Checking previousStaminaValue catches cases where we were already below threshold last tick,
        // preventing us from restoring stamina that was already critically low.
        if (currentStamina <= minStaminaThreshold || previousStaminaValue <= minStaminaThreshold) {
            // Update previous stamina for next tick
            this.previousStamina.put(ref, currentStamina);
            return;
        }
        
        // Only restore if stamina was actually drained
        if (drainAmount > 0.0F) {
            // Get config multiplier
            double multiplier = this.plugin.getConfig().get().getStaminaDrainMultiplier();
            
            // Calculate how much to restore (e.g., if multiplier is 0.5, restore 50% of drain)
            float restoreAmount = (float)(drainAmount * (1.0 - multiplier));
            
            // Restore stamina (this effectively reduces the drain rate)
            if (restoreAmount > 0.0F) {
                // Calculate what the stamina would be after restoration
                float staminaAfterRestore = currentStamina + restoreAmount;
                
                // Only restore if the result would still be above the threshold
                // This ensures we don't prevent the game from stopping sprinting at minimum stamina
                if (staminaAfterRestore > minStaminaThreshold) {
                    statMap.addStatValue(this.staminaIndex, restoreAmount);
                    // Update previous stamina to the restored value for accurate tracking next tick
                    this.previousStamina.put(ref, staminaAfterRestore);
                } else {
                    // Don't restore if it would result in stamina at or below threshold
                    this.previousStamina.put(ref, currentStamina);
                }
            } else {
                // No restore needed
                this.previousStamina.put(ref, currentStamina);
            }
        } else {
            // No drain or gained stamina
            this.previousStamina.put(ref, currentStamina);
        }
    }
}
