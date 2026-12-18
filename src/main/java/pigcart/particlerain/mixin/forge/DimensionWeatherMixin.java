//? if forge {
/*package pigcart.particlerain.mixin.forge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pigcart.particlerain.WeatherPacketTrace;

import static pigcart.particlerain.config.ConfigManager.getConfig;

// TFOT uses shared weather. Seed the new client world before it replaces the old one.
@Mixin(ClientPacketListener.class)
public abstract class DimensionWeatherMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow private ClientLevel level;
    @Unique private WeatherPacketTrace.Observation particlerain$pendingWeather;

    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void particlerain$traceWeatherLogin(ClientboundLoginPacket packet, CallbackInfo ci) {
        WeatherPacketTrace.login(level);
    }

    @Inject(method = "handleGameEvent", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V"))
    private void particlerain$traceWeatherIncoming(ClientboundGameEventPacket packet, CallbackInfo ci) {
        particlerain$pendingWeather = WeatherPacketTrace.incoming(level, packet);
    }

    @Inject(method = "handleGameEvent", at = @At("TAIL"))
    private void particlerain$traceWeatherHandled(ClientboundGameEventPacket packet, CallbackInfo ci) {
        WeatherPacketTrace.handled(particlerain$pendingWeather, level);
        particlerain$pendingWeather = null;
    }

    @Inject(method = "handleRespawn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;setLevel(Lnet/minecraft/client/multiplayer/ClientLevel;)V"))
    private void particlerain$preserveDimensionWeather(ClientboundRespawnPacket packet, CallbackInfo ci) {
        // Only reached on the client thread during a dimension replacement, not on login.
        // The listener has already created its new level; Minecraft still holds the old one.
        ClientLevel previous = minecraft.level;
        boolean carried = getConfig().weatherOverrides.preserveDimensionWeather
                && previous != null && previous != level && !previous.dimension().equals(level.dimension());
        if (carried) {
            level.getLevelData().setRaining(previous.getLevelData().isRaining());
            level.setRainLevel(previous.getRainLevel(1.0F));
            // getThunderLevel() multiplies by rain intensity. Copy the raw value instead.
            level.setThunderLevel(previous.thunderLevel);
        }
        WeatherPacketTrace.dimensionChanged(previous, level, carried);

        // No cache/tick loop and no interception of weather packets: subsequent server
        // updates replace this initial state normally, including explicit clear weather.
    }
}
*///?}
