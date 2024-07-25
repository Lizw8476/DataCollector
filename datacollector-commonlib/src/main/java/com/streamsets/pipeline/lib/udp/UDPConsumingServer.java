package com.streamsets.pipeline.lib.udp;

import com.streamsets.pipeline.lib.network.BaseNettyServer;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.PooledByteBufAllocator;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.epoll.EpollChannelOption;
import io.netty.channel.epoll.EpollDatagramChannel;
import io.netty.channel.epoll.EpollEventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioDatagramChannel;
import java.util.List;

public class UDPConsumingServer extends BaseNettyServer {
   private final SimpleChannelInboundHandler handler;

   public UDPConsumingServer(boolean enableEpoll, int numThreads, List addresses, UDPConsumer udpConsumer) {
      this(enableEpoll, numThreads, addresses, (SimpleChannelInboundHandler)(new UDPConsumingServerHandler(udpConsumer)));
   }

   public UDPConsumingServer(boolean enableEpoll, int numThreads, List addresses, SimpleChannelInboundHandler handler) {
      super(enableEpoll, numThreads, addresses);
      this.handler = handler;
   }

   protected Bootstrap bootstrap(boolean enableEpoll) {
      if (enableEpoll) {
         enableDirectBuffers();
         EventLoopGroup group = new EpollEventLoopGroup(this.numThreads);
         this.groups.add(group);
         return (Bootstrap)((Bootstrap)((Bootstrap)((Bootstrap)((Bootstrap)((Bootstrap)(new Bootstrap()).group(group)).channel(EpollDatagramChannel.class)).handler(this.handler)).option(EpollChannelOption.SO_REUSEADDR, true)).option(EpollChannelOption.SO_REUSEPORT, true)).option(ChannelOption.ALLOCATOR, PooledByteBufAllocator.DEFAULT);
      } else {
         disableDirectBuffers();
         EventLoopGroup group = new NioEventLoopGroup(this.numThreads);
         this.groups.add(group);
         return (Bootstrap)((Bootstrap)((Bootstrap)((Bootstrap)((Bootstrap)(new Bootstrap()).group(group)).channel(NioDatagramChannel.class)).handler(this.handler)).option(ChannelOption.SO_REUSEADDR, true)).option(ChannelOption.ALLOCATOR, new PooledByteBufAllocator());
      }
   }
}
