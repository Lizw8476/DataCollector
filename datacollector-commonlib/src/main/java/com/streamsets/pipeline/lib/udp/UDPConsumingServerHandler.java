package com.streamsets.pipeline.lib.udp;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.ChannelHandler.Sharable;
import io.netty.channel.socket.DatagramPacket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Sharable
public class UDPConsumingServerHandler extends SimpleChannelInboundHandler<DatagramPacket> {
   private static final Logger LOG = LoggerFactory.getLogger(UDPConsumingServerHandler.class);
   private final UDPConsumer udpConsumer;

   public UDPConsumingServerHandler(UDPConsumer udpConsumer) {
      this.udpConsumer = udpConsumer;
   }

   public void channelReadComplete(ChannelHandlerContext ctx) {
      ctx.flush();
   }

   public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
      String msg = "Uncaught throwable in UDP Server: " + cause;
      LOG.error(msg, cause);
   }

   protected void channelRead0(ChannelHandlerContext ctx, DatagramPacket packet) throws Exception {
      this.udpConsumer.process(packet);
   }
}
