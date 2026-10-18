package dev.nandi0813.practice.testkit;

import com.github.retrooper.packetevents.PacketEventsAPI;
import com.github.retrooper.packetevents.injector.ChannelInjector;
import com.github.retrooper.packetevents.manager.player.PlayerManager;
import com.github.retrooper.packetevents.manager.protocol.ProtocolManager;
import com.github.retrooper.packetevents.manager.server.ServerManager;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.netty.NettyManager;
import java.lang.reflect.Proxy;

public final class StubPacketEvents extends PacketEventsAPI<Object> {

    private static <T> T noop(Class<T> type) {
        return type.cast(Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[] {type},
                (proxy, method, args) -> defaultValue(method.getReturnType())));
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == short.class) return (short) 0;
        if (type == byte.class) return (byte) 0;
        if (type == double.class) return 0d;
        if (type == float.class) return 0f;
        if (type == char.class) return '\0';
        return null;
    }

    @Override
    public boolean isLoaded() {
        return true;
    }

    @Override
    public void init() {}

    @Override
    public boolean isInitialized() {
        return true;
    }

    @Override
    public boolean isTerminated() {
        return false;
    }

    @Override
    public Object getPlugin() {
        return null;
    }

    @Override
    public ServerManager getServerManager() {
        return ServerManager.class.cast(Proxy.newProxyInstance(
                ServerManager.class.getClassLoader(),
                new Class<?>[] {ServerManager.class},
                (proxy, method, args) -> method.getReturnType() == ServerVersion.class
                        ? ServerVersion.V_26_1_2
                        : defaultValue(method.getReturnType())));
    }

    @Override
    public ProtocolManager getProtocolManager() {
        return noop(ProtocolManager.class);
    }

    @Override
    public PlayerManager getPlayerManager() {
        return noop(PlayerManager.class);
    }

    @Override
    public NettyManager getNettyManager() {
        return noop(NettyManager.class);
    }

    @Override
    public ChannelInjector getInjector() {
        return noop(ChannelInjector.class);
    }
}
