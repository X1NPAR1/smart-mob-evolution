package com.smartmobevolution.mixin;

import com.smartmobevolution.SMEServices;
import com.smartmobevolution.observer.ObservedEvent;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Observes shield usage. When a player takes damage we record whether they were actively
 * blocking, which feeds the shield-usage rate in their combat profile. This is the one signal
 * not cleanly available through a Fabric callback, so a minimal {@code @Inject} is used.
 */
@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin {

    @Inject(method = "damage", at = @At("HEAD"))
    private void sme$observeShield(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        ServerPlayerEntity self = (ServerPlayerEntity) (Object) this;
        SMEServices services = SMEServices.get();
        if (services == null) {
            return;
        }
        // Only count hits from living attackers (i.e. mob combat), not fall/lava/etc.
        if (source.getAttacker() != null) {
            services.observerService().submit(ObservedEvent.shieldBlock(self.getUuid(), self.isBlocking()));
            // Feed fair pressure distribution: this player just absorbed mob attention.
            services.coopObserver().recordPressure(self.getUuid());
        }
    }
}
