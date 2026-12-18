//? if forge {
/*package pigcart.particlerain.mixin.forge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static pigcart.particlerain.config.ConfigManager.getConfig;

/** TFOT uses shared weather. Seed the new client world before it replaces the old one. */
@Mixin(ClientPacketListener.class)
public abstract class DimensionWeatherMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow private ClientLevel level;

    @Inject(method = "handleRespawn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;setLevel(Lnet/minecraft/client/multiplayer/ClientLevel;)V"))
    private void particlerain$preserveDimensionWeather(ClientboundRespawnPacket packet, CallbackInfo ci) {
        if (!getConfig().weatherOverrides.preserveDimensionWeather) return;

        // Only reached on the client thread during a dimension replacement, not on login.
        // The listener has already created its new level; Minecraft still holds the old one.
        ClientLevel previous = minecraft.level;
        if (previous == null || previous == level || previous.dimension().equals(level.dimension())) return;

        level.getLevelData().setRaining(previous.getLevelData().isRaining());
        level.setRainLevel(previous.getRainLevel(1.0F));
        // getThunderLevel() multiplies by rain intensity. Copy the raw value instead.
        level.setThunderLevel(previous.thunderLevel);

        // No cache/tick loop and no interception of weather packets: subsequent server
        // updates replace this initial state normally, including explicit clear weather.
    }
}
*///?}
