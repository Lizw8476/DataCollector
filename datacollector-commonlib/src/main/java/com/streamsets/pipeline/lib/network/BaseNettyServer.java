package com.streamsets.pipeline.lib.network;

import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.impl.Utils;
import io.netty.bootstrap.AbstractBootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.EventLoopGroup;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class BaseNettyServer {
   private static final Logger LOG = LoggerFactory.getLogger(BaseNettyServer.class);
   protected static final String NETTY_UNSAFE = "io.netty.noUnsafe";
   protected final boolean enableEpoll;
   protected final int numThreads;
   protected final List addresses;
   protected final List channelFutures = new ArrayList();
   protected final List groups = new ArrayList();
   private static boolean directBuffersDisabled = false;
   private static boolean directBuffersEnabled = false;

   public BaseNettyServer(boolean enableEpoll, int numThreads, List addresses) {
      this.enableEpoll = enableEpoll;
      this.numThreads = numThreads;
      this.addresses = ImmutableList.copyOf(addresses);
   }

   public void listen() throws Exception {
      Iterator var1 = this.addresses.iterator();

      while(true) {
         while(var1.hasNext()) {
            SocketAddress address = (SocketAddress)var1.next();
            AbstractBootstrap b = this.bootstrap(this.enableEpoll);
            LOG.info("Starting server on address {}", address);
            if (this.enableEpoll) {
               for(int i = 0; i < this.numThreads; ++i) {
                  ChannelFuture channelFuture = b.bind(address).sync();
                  this.channelFutures.add(channelFuture);
               }
            } else {
               ChannelFuture channelFuture = b.bind(address).sync();
               this.channelFutures.add(channelFuture);
            }
         }

         return;
      }
   }

   protected abstract AbstractBootstrap bootstrap(boolean var1);

   public void close() {
      LOG.info("Closing server channels");
      Iterator var1 = this.channelFutures.iterator();

      while(var1.hasNext()) {
         ChannelFuture channelFuture = (ChannelFuture)var1.next();
         if (channelFuture != null) {
            channelFuture.channel().disconnect().awaitUninterruptibly();
            channelFuture.channel().close().awaitUninterruptibly();
         }
      }

      this.shutdownGroups();
   }

   public void destroy() {
      LOG.info("Destroying server on address(es) {}", this.addresses);
      Iterator var1 = this.channelFutures.iterator();

      while(var1.hasNext()) {
         ChannelFuture channelFuture = (ChannelFuture)var1.next();
         if (channelFuture != null && channelFuture.isCancellable()) {
            channelFuture.cancel(true);
         }
      }

      try {
         this.shutdownGroups();
      } finally {
         this.channelFutures.clear();
      }

   }

   public void start() {
      Utils.checkNotNull(this.channelFutures, "Channel future cannot be null");
      Utils.checkState(!this.groups.isEmpty(), "Event group cannot be null");
      Iterator var1 = this.channelFutures.iterator();

      while(var1.hasNext()) {
         ChannelFuture channelFuture = (ChannelFuture)var1.next();
         channelFuture.channel().closeFuture();
      }

   }

   private void shutdownGroups() {
      Iterator var1 = this.groups.iterator();

      while(var1.hasNext()) {
         EventLoopGroup group = (EventLoopGroup)var1.next();
         if (group != null && !group.isShutdown() && !group.isShuttingDown()) {
            try {
               group.shutdownGracefully().get();
            } catch (InterruptedException var4) {
               LOG.error("InterruptedException thrown while shutting down: " + var4, var4);
               Thread.currentThread().interrupt();
            } catch (Exception var5) {
               LOG.error("Unexpected error shutting down: " + var5, var5);
            }
         }
      }

   }

   protected static void disableDirectBuffers() {
      if (directBuffersEnabled) {
         LOG.warn("Calling disableDirectBuffers, but Netty direct buffers were previously enabled");
      }

      LOG.info("Disabling Netty direct buffers");
      directBuffersDisabled = true;
      System.setProperty("io.netty.noUnsafe", "true");
   }

   protected static void enableDirectBuffers() {
      if (directBuffersDisabled) {
         LOG.warn("Calling enableDirectBuffers, but Netty direct buffers were previously disabled");
      }

      LOG.info("Enabling Netty direct buffers");
      directBuffersEnabled = true;
      System.setProperty("io.netty.noUnsafe", "false");
   }
}
