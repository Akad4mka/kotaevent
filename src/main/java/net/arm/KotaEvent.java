package net.arm;

import net.fabricmc.api.ModInitializer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KotaEvent implements ModInitializer {
	public static final String MOD_ID = "kotaevent";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("KotaEvent mod initialized. Developed by Akad4mka.");
	}

}