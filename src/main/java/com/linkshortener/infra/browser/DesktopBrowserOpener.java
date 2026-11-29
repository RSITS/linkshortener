package com.linkshortener.infra.browser;

import com.linkshortener.core.port.BrowserOpener;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

public final class DesktopBrowserOpener implements BrowserOpener {

    @Override
    public boolean open(String url) {
        try {
            if (!Desktop.isDesktopSupported()) {
                return false;
            }
            Desktop desktop = Desktop.getDesktop();
            if (!desktop.isSupported(Desktop.Action.BROWSE)) {
                return false;
            }
            desktop.browse(new URI(url));
            return true;
        } catch (UnsupportedOperationException | IOException | URISyntaxException e) {
            System.err.println("Не удалось открыть браузер: " + e.getMessage());
            return false;
        }
    }
}