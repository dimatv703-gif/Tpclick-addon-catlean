package dev.dimatv703.clicktp

import su.catlean.api.addon.CatLeanAddon
import su.catlean.api.addon.CatLeanApi

object ClickTPAddon : CatLeanAddon {
    override fun onCatLeanAddon(api: CatLeanApi) {
        api.registry.registerModule(ClickTPModule)
        api.logger("clicktp").info("ClickTP addon loaded")
    }
}
