package org.mtr.init;

import org.mtr.mapping.registry.RegistryClient;
import org.mtr.mod.InitClient;
import org.mtr.mod.solid.SolidVehicles;

public final class ClientProxy extends CommonProxy {

	@Override
	public void preInit() {
		InitClient.init();
		SolidVehicles.init();
	}

	@Override
	public void init() {
		RegistryClient.loadResources();
	}
}
