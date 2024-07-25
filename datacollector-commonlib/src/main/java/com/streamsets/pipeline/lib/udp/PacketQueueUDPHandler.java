package com.streamsets.pipeline.lib.udp;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.ChannelHandler.Sharable;
import io.netty.channel.socket.DatagramPacket;
import java.util.Map;
import java.util.concurrent.BlockingDeque;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Sharable
public class PacketQueueUDPHandler extends SimpleChannelInboundHandler<DatagramPacket> {
   private static final Logger LOG = LoggerFactory.getLogger(PacketQueueUDPHandler.class);
   public static final String GAUGE_PACKET_QUEUE_SIZE = "Queue Size";
   public static final String GAUGE_NUM_DROPPED_PACKETS = "Dropped Packets";
   public static final String GAUGE_NUM_QUEUED_PACKETS = "Queued Packets";
   private final Map gaugeMap;
   private AtomicLong droppedPacketCount = new AtomicLong();
   private AtomicLong queuedPacketCount = new AtomicLong();
   private final BlockingDeque queue;

   public PacketQueueUDPHandler(Map gaugeMap, int packetQueueSize) {
      this.gaugeMap = gaugeMap;
      this.queue = new LinkedBlockingDeque(packetQueueSize);
   }

   public void channelReadComplete(ChannelHandlerContext ctx) {
      ctx.flush();
   }

   public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
      String msg = "Uncaught throwable in UDP Server: " + cause;
      LOG.error(msg, cause);
   }

   protected void channelRead0(ChannelHandlerContext ctx, DatagramPacket packet) throws Exception {
      packet.retain();
      boolean succeeded = this.queue.offer(packet);
      if (succeeded) {
         this.gaugeMap.put("Queued Packets", this.queuedPacketCount.incrementAndGet());
         this.gaugeMap.put("Queue Size", this.queue.size());
      } else {
         this.gaugeMap.put("Dropped Packets", this.droppedPacketCount.incrementAndGet());
         packet.release();
      }

   }

   public BlockingDeque getPacketQueue() {
      return this.queue;
   }
}
