/*
 * This file is part of ViaProxyAuthHook - https://github.com/ViaVersionAddons/ViaProxyAuthHook
 * Copyright (C) 2024-2027 RK_01/RaphiMC and contributors
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package net.raphimc.authhook;

import net.lenni0451.lambdaevents.EventHandler;
import net.lenni0451.reflect.Enums;
import net.lenni0451.reflect.stream.RStream;
import net.raphimc.authhook.config.AuthHookConfig;
import net.raphimc.authhook.httpserver.HttpServer;
import net.raphimc.viaproxy.ViaProxy;
import net.raphimc.viaproxy.plugins.ViaProxyPlugin;
import net.raphimc.viaproxy.plugins.events.JoinServerRequestEvent;
import net.raphimc.viaproxy.plugins.events.ViaProxyLoadedEvent;
import net.raphimc.viaproxy.protocoltranslator.viaproxy.ViaProxyConfig;
import net.raphimc.viaproxy.ui.I18n;
import net.raphimc.viaproxy.util.AddressUtil;
import net.raphimc.viaproxy.util.logging.Logger;

import java.net.InetSocketAddress;
import java.util.Map;
import java.util.Properties;

public class AuthHook extends ViaProxyPlugin {

    private static ViaProxyConfig.AuthMethod AUTH_HOOK;
    private HttpServer httpServer;

    @Override
    public void onEnable() {
        ViaProxy.EVENT_MANAGER.register(this);
        AuthHookConfig.load(this.getDataFolder());

        this.httpServer = new HttpServer((InetSocketAddress) AuthHookConfig.bindAddress);
        Logger.LOGGER.info("AuthHook is listening on http://{}", AddressUtil.toString(AuthHookConfig.bindAddress));

        AUTH_HOOK = Enums.newInstance(ViaProxyConfig.AuthMethod.class, "AUTH_HOOK", ViaProxyConfig.AuthMethod.values().length, new Class[]{String.class}, new Object[]{"authhook.auth_method.name"});
        Enums.addEnumInstance(ViaProxyConfig.AuthMethod.class, AUTH_HOOK);
    }

    @EventHandler
    private void onViaProxyLoaded(final ViaProxyLoadedEvent event) {
        if (!ViaProxy.getConfig().getFrontend().isOnlineMode()) {
            Logger.LOGGER.warn("Proxy online mode is disabled, please enable it to use the AuthHook plugin!");
            Logger.LOGGER.warn("Without online mode the AuthHook plugin would be effectively useless and allow anyone to connect to your server without authentication.");
            Logger.LOGGER.info("Force enabling online mode");
            ViaProxy.getConfig().getFrontend().setOnlineMode(true);
        }

        final Map<String, Properties> locales = RStream.of(I18n.class).fields().by("LOCALES").get();
        locales.get("en_US").setProperty(AUTH_HOOK.getGuiTranslationKey(), "Use AuthHook");
    }

    @EventHandler
    private void onJoinServerRequest(final JoinServerRequestEvent event) {
        if (ViaProxy.getConfig().getBackend().getAuthMethod() == AUTH_HOOK) {
            this.httpServer.addPendingConnection(event.getServerIdHash(), event.getProxyConnection());
            event.setCancelled(true);
        }
    }

}
