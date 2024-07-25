package com.streamsets.pipeline.stage.webclient.common.proxy;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import java.net.InetSocketAddress;
import java.net.MalformedURLException;
import java.net.Proxy;
import java.net.URL;
import java.net.Proxy.Type;
import java.util.Optional;

public class WebClientProxyFactory {
   private final WebClientRealm realm;

   public WebClientProxyFactory(WebClientRealm realm) {
      this.realm = realm;
   }

   public Optional create() {
      Proxy proxy = null;
      if (this.realm.getConfiguration().connection().proxyEnabled()) {
         String proxyServer = this.realm.getConfiguration().connection().proxyServer();

         try {
            URL url = new URL(proxyServer);
            int port = url.getPort() != -1 ? url.getPort() : url.getDefaultPort();
            proxy = new Proxy(this.getProxyType(url), new InetSocketAddress(url.getHost(), port));
         } catch (MalformedURLException var5) {
            throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0044, new Object[]{proxyServer, var5.toString(), var5});
         }
      }

      return Optional.ofNullable(proxy);
   }

   private Proxy.Type getProxyType(URL url) {
      Proxy.Type var10000;
      switch (url.getProtocol()) {
         case "http":
         case "https":
            var10000 = Type.HTTP;
            break;
         case "socks":
            var10000 = Type.SOCKS;
            break;
         default:
            throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0044, new Object[]{url, Utils.format("protocol '{}' is not supported", new Object[]{url.getProtocol()})});
      }

      return var10000;
   }
}
