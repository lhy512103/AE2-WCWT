package com.lhy.wcwt.compat;

import appeng.api.networking.IGrid;
import appeng.helpers.patternprovider.PatternContainer;
import cn.dancingsnow.neoecoae.api.IECOPatternStorage;
import cn.dancingsnow.neoecoae.api.IECOPatternStorageService;
import com.lhy.wcwt.WcwtMod;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

public final class NeoEcoApiCompat {
    private static final String MOD_ID = "neoecoae";

    private NeoEcoApiCompat() {
    }

    public static boolean uploadPatternToEcoStorage(IGrid grid, ItemStack pattern) {
        if (!ModList.get().isLoaded(MOD_ID)) {
            return false;
        }
        IECOPatternStorageService service = grid.getService(IECOPatternStorageService.class);
        if (service == null) {
            return false;
        }
        IECOPatternStorage storage = service.getPatternStorage();
        return storage != null && insertPattern(storage, pattern);
    }

    /**
     * Neo ECO AE Extension 20.5.10 changed the return type from an enum to a boolean. A direct call only works with the
     * version it was compiled against, so the method is looked up by its name.
     */
    private static boolean insertPattern(IECOPatternStorage storage, ItemStack pattern) {
        try {
            Object result = IECOPatternStorage.class.getMethod("insertPattern", ItemStack.class)
                    .invoke(storage, pattern);
            return Boolean.TRUE.equals(result) || result instanceof Enum<?> state && state.name().equals("INSERTED");
        } catch (ReflectiveOperationException e) {
            WcwtMod.LOGGER.error("Could not upload a pattern to the storage of Neo ECO AE Extension", e);
            return false;
        }
    }

    public static boolean isEcoPatternProvider(PatternContainer provider) {
        return ModList.get().isLoaded(MOD_ID) && provider instanceof IECOPatternStorage;
    }
}
