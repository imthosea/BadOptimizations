package me.thosea.badoptimizations.mixin;

import me.thosea.badoptimizations.vcommon.config.Config;
import me.thosea.badoptimizations.vcommon.hook.CacheHooks;
import me.thosea.badoptimizations.vcommon.platform.BadMcVersion;
import me.thosea.badoptimizations.vcommon.platform.PlatformMethods;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

@SuppressWarnings("unused")
public final class BOMixinPlugin implements IMixinConfigPlugin {
	private static final boolean isOnServer = PlatformMethods.INSTANCE.isOnServer();
	// remap-independent way to get it
	private static final int mixinPackageLength = BOMixinPlugin.class.getName().indexOf("BOMixinPlugin");

	@Override
	public void onLoad(String mixinPackage) {
		if(isOnServer) return;
		Config.init();
		CacheHooks.init();
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixin) {
		if(isOnServer) return false;
		String[] split = mixin.substring(mixinPackageLength).split("\\.");
		return switch(split[0]) {
			case "configerror" -> Config.isError;
			case "debughud" -> Config.showF3Text;
			case "fov" -> Config.removeRedundantFovCalcs;
			case "debugrender" -> {
				if(!Config.debugRendererDisableIfNotNeeded) yield false;
				else if(split[1].equals("oldv")) yield BadMcVersion.isAtMost(21, 10);
				else if(split[1].equals("newv")) yield BadMcVersion.isAtLeast(21, 11);
				else yield true;
			}
			case "lightmap" -> {
				if(!Config.lightmapCaching) yield false;
				else if(split[1].equals("oldv")) yield BadMcVersion.isAtMost(21, 10);
				else if(split[1].equals("newv")) yield BadMcVersion.isAtLeast(21, 11);
				else yield true;
			}
			case "particle" -> Config.particleManagerOptimization;
			case "renderblockentity" -> Config.blockEntityRendererCaching;
			case "renderentity" -> Config.entityRendererCaching;
			case "skyangle" -> Config.skyAngleCaching && BadMcVersion.isAtMost(21, 10);
			case "skycolor" -> Config.skyColorCaching && BadMcVersion.isAtMost(21, 10);
			case "toast" -> Config.toastOptimizations;
			case "tutorial" -> Config.removeTutorialIfNotDemo;
			default -> throw new RuntimeException("No config option for mixin " + mixin);
		};
	}

	// blah
	@Override
	public String getRefMapperConfig() {return null;}
	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
	@Override
	public List<String> getMixins() {return null;}
	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}