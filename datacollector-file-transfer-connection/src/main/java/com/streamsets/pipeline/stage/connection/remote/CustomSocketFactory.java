package com.streamsets.pipeline.stage.connection.remote;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.MalformedURLException;
import java.net.Proxy;
import java.net.Socket;
import java.net.URL;
import java.net.Proxy.Type;
import javax.net.SocketFactory;

public class CustomSocketFactory extends SocketFactory {
   private Proxy proxy = null;

   public Proxy getProxy() {
      return this.proxy;
   }

   public void setProxy(ProxyType proxyType, String proxyAddress) throws MalformedURLException {
      URL proxyURL = new URL(proxyAddress);
      InetSocketAddress proxySocketAddress = new InetSocketAddress(proxyURL.getHost(), proxyURL.getPort());
      switch (proxyType) {
         case HTTP:
            this.proxy = new Proxy(Type.HTTP, proxySocketAddress);
            break;
         case SOCKS:
            this.proxy = new Proxy(Type.SOCKS, proxySocketAddress);
      }

   }

   public Socket createSocket() {
      return this.proxy == null ? new Socket() : new Socket(this.proxy);
   }

   public Socket createSocket(String host, int port) throws IOException {
      return new Socket(host, port);
   }

   public Socket createSocket(InetAddress address, int port) throws IOException {
      return new Socket(address, port);
   }

   public Socket createSocket(String host, int port, InetAddress clientAddress, int clientPort) throws IOException {
      return new Socket(host, port, clientAddress, clientPort);
   }

   public Socket createSocket(InetAddress address, int port, InetAddress clientAddress, int clientPort) throws IOException {
      return new Socket(address, port, clientAddress, clientPort);
   }
}
