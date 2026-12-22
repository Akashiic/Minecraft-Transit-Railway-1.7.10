package org.mtr.init;

import org.mtr.mapping.registry.RegistryClient;
import org.mtr.mod.InitClient;

public final class ClientProxy extends CommonProxy {

	@Override
	public void preInit() {
		InitClient.init();
	}

	@Override
	public void init() {
		RegistryClient.loadResources();
	}
}
