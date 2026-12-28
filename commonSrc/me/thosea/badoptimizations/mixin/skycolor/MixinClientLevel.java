package me.thosea.badoptimizations.mixin.skycolor;

import me.thosea.badoptimizations.interfaces.BiomeSkyColorGetter;
import me.thosea.badoptimizations.utils.BadVersionHacks;
import me.thosea.badoptimizations.utils.CommonColorFactors;
import me.thosea.badoptimizations.vcommon.config.Config;
import me.thosea.badoptimizations.vcommon.hook.CacheHooks;
import me.thosea.badoptimizations.vcommon.platform.BadMcVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static me.thosea.badoptimizations.utils.CommonColorFactors.lastLightningTicks;
import static me.thosea.badoptimizations.utils.CommonColorFactors.rainGradientMultiplier;
import static me.thosea.badoptimizations.utils.CommonColorFactors.thunderGradientMultiplier;

@Mixin(ClientLevel.class)
public abstract class MixinClientLevel {
	@Shadow @Final private Minecraft minecraft;

	private final BiomeSkyColorGetter bo$biomeColors = new BiomeSkyColorGetter(((Level) (Object) this).getBiomeManager());
	private final CommonColorFactors bo$commonFactors = CommonColorFactors.SKY_COLOR;

	private int bo$skyColorCache;

	private int bo$lastBiomeColor = Integer.MIN_VALUE;
	private Vec3 bo$biomeColorVector = Vec3.ZERO;

	@Inject(method = "getSkyColor", at = @At("HEAD"), cancellable = true)
	private void onGetSkyColor(Vec3 cameraPos, float tickDelta, CallbackInfoReturnable<Object> cir) {
		if(minecraft.player == null) return;

		CommonColorFactors.tick();

		if(this.bo$commonFactors.didTickChange()) {
			if(bo$isBiomeDirty(cameraPos.subtract(2.0, 2.0, 2.0).scale(0.25))) {
				bo$commonFactors.updateLastTime();
				// Do vanilla behavior, so surrounding biomes are factored in
				return;
			} else if(bo$commonFactors.isDirty() || bo$commonFactors.getTimeDelta() >= Config.skyColorTimeForUpdate || CacheHooks.invokeSkyColor()) {
				bo$skyColorCache = bo$calcSkyColor(tickDelta);
				bo$commonFactors.updateLastTime();
			}
		}

		if(BadMcVersion.isAtLeast(21, 2)) {
			// CallbackInfoReturnable<Integer>
			cir.setReturnValue(bo$skyColorCache);
		} else {
			// CallbackInfoReturnable<Vec3>
			cir.setReturnValue(Vec3.fromRGB24(bo$skyColorCache));
		}
	}

	private boolean bo$isBiomeDirty(Vec3 pos) {
		int x = Mth.floor(pos.x);
		int y = Mth.floor(pos.y);
		int z = Mth.floor(pos.z);
		int color = bo$lastBiomeColor;
		if(bo$checkBiome(x + 3, y + 3, z + 3, color)) return true;
		if(bo$checkBiome(x + 3, y - 2, z + 3, color)) return true;
		if(bo$checkBiome(x + 3, y + 3, z - 2, color)) return true;
		if(bo$checkBiome(x + 3, y - 2, z - 2, color)) return true;
		if(bo$checkBiome(x - 2, y - 2, z - 2, color)) return true;
		if(bo$checkBiome(x - 2, y + 3, z - 2, color)) return true;
		if(bo$checkBiome(x - 2, y - 2, z + 3, color)) return true;
		if(bo$checkBiome(x - 2, y + 3, z + 3, color)) return true;
		return false;
	}
	private boolean bo$checkBiome(int x, int y, int z, int color) {
		// make sure this stays small so it gets inlined!
		int newColor = bo$biomeColors.get(x, y, z);
		if(newColor != color) {
			bo$changeColor(newColor);
			return true;
		} else {
			return false;
		}
	}
	private void bo$changeColor(int color) {
		bo$lastBiomeColor = color;
		bo$biomeColorVector = Vec3.fromRGB24(color);
	}

	private int bo$calcSkyColor(float delta) {
		Level level = BadVersionHacks.cast(this);
		float angle = Mth.cos(level.getTimeOfDay(1.0f) * 6.2831855F) * 2.0F + 0.5F;
		angle = Mth.clamp(angle, 0.0F, 1.0F);

		double x = bo$biomeColorVector.x * angle;
		double y = bo$biomeColorVector.y * angle;
		double z = bo$biomeColorVector.z * angle;

		if(rainGradientMultiplier > 0.0f) {
			double color = (x * 0.3F + y * 0.59F + z * 0.11F) * 0.6F;

			x = x * rainGradientMultiplier + color * (1.0 - rainGradientMultiplier);
			y = y * rainGradientMultiplier + color * (1.0 - rainGradientMultiplier);
			z = z * rainGradientMultiplier + color * (1.0 - rainGradientMultiplier);
		}
		if(thunderGradientMultiplier > 0.0f) {
			double color = (x * 0.3F + y * 0.59F + z * 0.11F) * 0.2F;

			x = x * thunderGradientMultiplier + color * (1.0 - thunderGradientMultiplier);
			y = y * thunderGradientMultiplier + color * (1.0 - thunderGradientMultiplier);
			z = z * thunderGradientMultiplier + color * (1.0 - thunderGradientMultiplier);
		}
		if(lastLightningTicks > 0) {
			float lightningMultiplier = lastLightningTicks - delta;
			if(lightningMultiplier > 1.0F) {
				lightningMultiplier = 1.0F;
			}

			lightningMultiplier *= 0.45F;
			x = x * (1.0F - lightningMultiplier) + 0.8F * lightningMultiplier;
			y = y * (1.0F - lightningMultiplier) + 0.8F * lightningMultiplier;
			z = z * (1.0F - lightningMultiplier) + lightningMultiplier;
		}

		return BadVersionHacks.toColorInt(x, y, z);
	}

	@Inject(method = "getSkyColor", at = @At("RETURN"))
	private void afterGetSkyColor(Vec3 cameraPos, float tickDelta, CallbackInfoReturnable<Object> cir) {
		if(BadMcVersion.isAtLeast(21, 2)) {
			// CallbackInfoReturnable<Integer>
			bo$skyColorCache = (int) cir.getReturnValue();
		} else {
			// CallbackInfoReturnable<Vec3>
			Vec3 vec = (Vec3) cir.getReturnValue();
			bo$skyColorCache = BadVersionHacks.toColorInt(vec.x, vec.y, vec.z);
		}
	}

	protected MixinClientLevel() {}
}