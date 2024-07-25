package com.streamsets.pipeline.stage.origin.tcp;

import com.streamsets.pipeline.lib.network.BaseNettyServer;
import io.netty.bootstrap.AbstractBootstrap;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.epoll.EpollChannelOption;
import io.netty.channel.epoll.EpollEventLoopGroup;
import io.netty.channel.epoll.EpollServerSocketChannel;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import java.util.List;

public class TCPConsumingServer extends BaseNettyServer {
   private static final int NUM_BOSS_THREADS = 1;
   private static final int SOCKET_MAX_INBOUND_CONNECTION_QUEUE_DEPTH = 128;
   private static final boolean SOCKET_KEEPALIVE = true;
   private final ChannelInitializer channelInitializer;

   public TCPConsumingServer(boolean enableEpoll, int numThreads, List addresses, ChannelInitializer channelInitializer) {
      super(enableEpoll, numThreads, addresses);
      this.channelInitializer = channelInitializer;
   }

   protected AbstractBootstrap bootstrap(boolean enableEpoll) {
      ServerBootstrap b;
      if (enableEpoll) {
         enableDirectBuffers();
         EpollEventLoopGroup bossGroup = new EpollEventLoopGroup(1);
         EventLoopGroup workerGroup = new EpollEventLoopGroup(this.numThreads);
         this.groups.add(bossGroup);
         this.groups.add(workerGroup);
         b = new ServerBootstrap();
         ((ServerBootstrap)((ServerBootstrap)((ServerBootstrap)((ServerBootstrap)b.group(bossGroup, workerGroup).channel(EpollServerSocketChannel.class)).childHandler(this.channelInitializer).option(EpollChannelOption.SO_REUSEADDR, true)).option(EpollChannelOption.SO_REUSEPORT, true)).option(ChannelOption.SO_BACKLOG, 128)).childOption(ChannelOption.SO_KEEPALIVE, true);
         return b;
      } else {
         disableDirectBuffers();
         EventLoopGroup bossGroup = new NioEventLoopGroup(1);
         EventLoopGroup workerGroup = new NioEventLoopGroup(this.numThreads);
         this.groups.add(bossGroup);
         this.groups.add(workerGroup);
         b = new ServerBootstrap();
         ((ServerBootstrap)((ServerBootstrap)b.group(bossGroup, workerGroup).channel(NioServerSocketChannel.class)).childHandler(this.channelInitializer).option(ChannelOption.SO_BACKLOG, 128)).childOption(ChannelOption.SO_KEEPALIVE, true);
         return b;
      }
   }
}
