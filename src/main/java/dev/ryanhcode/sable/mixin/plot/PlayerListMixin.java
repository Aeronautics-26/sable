package dev.ryanhcode.sable.mixin.plot;

import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.core.Position;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import java.util.List;

/**
 * Forces distance-based packet broadcasting to take into account sublevels.
 * <p>
 * PORT-26.3: the distance goes through the player's own {@code getX()/getY()/getZ()} calls instead of reading the
 * position as a vector. Other mods (Steam 'n' Rails) wrap those exact calls inside this method; with the three calls
 * missing their wrapper found no target and the game failed to start whenever both mods were installed.
 */
@Mixin(PlayerList.class)
public class PlayerListMixin {

    @Shadow
    @Final
    private List<ServerPlayer> players;

    /**
     * @author RyanH
     * @reason Overwrite to make distance checks take into account sublevels
     */
    @Overwrite
    public void broadcast(@Nullable final Player player, final double x, final double y, final double z, final double maxDistance, final ResourceKey<Level> resourceKey, final Packet<?> packet) {
        final ActiveSableCompanion helper = Sable.HELPER;
        for (final ServerPlayer value : this.players) {
            final Level level = value.level();
            if (value != player && level.dimension() == resourceKey) {
                final double px = value.getX();
                final double py = value.getY();
                final double pz = value.getZ();
                final Vector3dc playerPos = helper.projectOutOfSubLevel(level, new Vector3d(px, py, pz), new Vector3d());
                final Vector3dc origin = helper.projectOutOfSubLevel(level, new Vector3d(x, y, z), new Vector3d());
                final double dist = playerPos.distanceSquared(origin);

                if (dist < maxDistance * maxDistance) {
                    value.connection.send(packet);
                }
            }
        }
    }
}
