package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import net.neoforged.bus.api.IEventBus;

/**
 * 客户端事件入口。
 * <p>1.21.11 的 {@code @EventBusSubscriber} 不再区分总线，模组总线（注册类）事件必须在这里显式挂接；
 * 游戏总线的监听仍用注解自动注册。
 */
public final class ClientBootstrap {
    public static void register(IEventBus modBus) {
        modBus.addListener(NukeClient::setup);
        modBus.addListener(NukeClient::registerScreens);
        modBus.addListener(NukeClient::registerModels);
        modBus.addListener(RitualClient::registerNetwork);
        modBus.addListener(RitualClient::registerFlash);
        modBus.addListener(RitualRenderTypes::registerPipelines);
    }

    private ClientBootstrap() { }
}
