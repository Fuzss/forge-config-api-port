package fuzs.forgeconfigapiport.neoforge.impl.services;

import fuzs.forgeconfigapiport.impl.services.CommonAbstractions;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.data.loading.DatagenModLoader;

public final class NeoForgeCommonAbstractions implements CommonAbstractions {

    @Override
    public boolean isDevelopmentEnvironment() {
        return !FMLEnvironment.isProduction();
    }

    @Override
    public boolean isDataGeneration() {
        return DatagenModLoader.isRunningDataGen();
    }
}
