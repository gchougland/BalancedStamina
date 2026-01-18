# Balanced Stamina

A Hytale server plugin that reduces stamina consumption while sprinting, making sprinting more balanced and less draining on player stamina.

## Features

- Configurable stamina drain reduction while sprinting
- Default configuration reduces stamina drain by 50% (multiplier of 0.5)
- Seamlessly integrates with Hytale's existing stamina system
- No changes to stamina regeneration rate - only affects drain while sprinting

## Installation

1. Build the plugin using Gradle:
   ```bash
   ./gradlew build
   ```

2. Copy the JAR file from `build/libs/BalancedStamina-1.0.0.jar` to your Hytale server's `run/mods/` directory

3. Restart your Hytale server

The plugin will automatically create a configuration file on first startup.

## Configuration

The configuration file is located at:
```
run/mods/hexvane_BalancedStamina/BalancedStamina.json
```

### Configuration Options

- **StaminaDrainMultiplier** (Double): Multiplier for stamina drain while sprinting
  - Default: `0.5` (50% of normal drain, effectively 50% reduction)
  - Range: `0.0` to `1.0` (or higher)
    - `0.0` = No stamina drain while sprinting
    - `0.5` = 50% of normal drain (50% reduction)
    - `1.0` = Normal stamina drain (no change)
    - `>1.0` = More than normal drain

### Example Configuration

```json
{
  "StaminaDrainMultiplier": 0.5
}
```

After modifying the configuration file, restart your server for changes to take effect.

## How It Works

Balanced Stamina runs as a `StatModifyingSystem` that operates after the regeneration system. It:

1. Monitors player stamina values each tick
2. Detects when stamina is drained while sprinting
3. Restores a portion of the drained stamina based on the `StaminaDrainMultiplier`
4. Only affects players who are currently sprinting

The mod modifies stamina drain rather than regeneration, so it only applies while actively sprinting.

## Requirements

- Hytale Server
- Java 25

## Credits

- **Author**: Hexvane
- **Group**: hexvane
- Built on the Hytale plugin template