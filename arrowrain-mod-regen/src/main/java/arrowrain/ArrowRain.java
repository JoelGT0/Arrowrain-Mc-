package arrowrain;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.*;

public class ArrowRain implements ModInitializer {
    private static final int HEIGHT = 10;    // Blöcke über dem Spieler
    private static final int INTERVAL = 1;   // jeden Tick
    private static final int COUNT = 5;      // Pfeile pro Tick
    private static final double RADIUS = 3;  // Streuung in Blöcken
    private static final int LIFETIME = 100; // Pfeile verschwinden nach 5 Sekunden

    private final Set<UUID> disabled = new HashSet<>();
    private final List<ArrowEntity> arrows = new ArrayList<>();
    private int ticks = 0;

    @Override
    public void onInitialize() {
        // /arrowrain schaltet den Pfeilregen an und aus
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) ->
            dispatcher.register(CommandManager.literal("arrowrain").executes(ctx -> {
                UUID id = ctx.getSource().getPlayerOrThrow().getUuid();
                boolean nowOn = disabled.remove(id);
                if (!nowOn) disabled.add(id);
                ctx.getSource().sendFeedback(() -> Text.literal("Pfeilregen: " + (nowOn ? "AN" : "AUS")), false);
                return 1;
            })));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            // alte Pfeile entfernen, damit nichts laggt
            arrows.removeIf(a -> {
                if (a.age > LIFETIME) a.discard();
                return a.isRemoved() || a.age > LIFETIME;
            });

            if (++ticks % INTERVAL != 0) return;

            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                if (p.isSpectator() || !p.isAlive() || disabled.contains(p.getUuid())) continue;
                for (int i = 0; i < COUNT; i++) {
                double dx = (Math.random() * 2 - 1) * RADIUS;
                double dz = (Math.random() * 2 - 1) * RADIUS;
                ArrowEntity arrow = new ArrowEntity(p.getEntityWorld(),
                        p.getX() + dx, p.getY() + HEIGHT, p.getZ() + dz, new ItemStack(Items.ARROW), null);
                arrow.setVelocity(0, -1, 0);
                arrow.pickupType = PersistentProjectileEntity.PickupPermission.DISALLOWED;
                p.getEntityWorld().spawnEntity(arrow);
                arrows.add(arrow);
                }
            }
        });
    }
}
