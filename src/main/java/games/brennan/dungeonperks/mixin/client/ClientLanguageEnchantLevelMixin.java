package games.brennan.dungeonperks.mixin.client;

import games.brennan.dungeonperks.perks.effects.crafter.EnchantLevelNames;
import net.minecraft.client.resources.language.ClientLanguage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Enchantment levels past X (Enchant Max, Enchant Bonus) read as Roman numerals in every language:
 * vanilla's lang files stop at {@code enchantment.level.10}, so a missing level key gets its numeral
 * ({@link EnchantLevelNames}) instead of the raw key. A language that has the key keeps its own text.
 */
@Mixin(ClientLanguage.class)
public abstract class ClientLanguageEnchantLevelMixin {

    @Inject(method = "getOrDefault(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;",
            at = @At("HEAD"), cancellable = true)
    private void dungeontrain$romanLevel(String key, String fallback, CallbackInfoReturnable<String> cir) {
        String roman = EnchantLevelNames.fallbackFor(key);
        if (roman != null && !((ClientLanguage) (Object) this).has(key)) cir.setReturnValue(roman);
    }
}
