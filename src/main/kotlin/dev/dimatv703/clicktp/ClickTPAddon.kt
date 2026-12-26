package dev.dimatv703.clicktp

import su.catlean.api.addon.CatLeanAddon
import su.catlean.api.addon.CatLeanApi

object ClickTPAddon : CatLeanAddon {
    override fun onCatLeanAddon(api: CatLeanApi) {
        api.registry.registerModule(ClickTPModule)
        api.registry.registerModule(EbatteSratteModule)
        api.registry.registerModule(TwerkModule)
        api.registry.registerModule(SkinDerpModule)
        api.logger("clicktp").info("ClickTP addon loaded")
    }
}
