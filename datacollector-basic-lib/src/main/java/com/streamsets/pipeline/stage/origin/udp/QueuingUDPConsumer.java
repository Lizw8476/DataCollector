package com.streamsets.pipeline.stage.origin.udp;

import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.parser.udp.AbstractParser;
import com.streamsets.pipeline.lib.udp.UDPConsumer;
import io.netty.buffer.ByteBuf;
import io.netty.channel.socket.DatagramPacket;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class QueuingUDPConsumer implements UDPConsumer {
   private static final Logger LOG = LoggerFactory.getLogger(QueuingUDPConsumer.class);
   private final AbstractParser parser;
   private final BlockingQueue queue;
   private final AtomicLong totalPackets;
   private final AtomicLong droppedPackets;

   public QueuingUDPConsumer(AbstractParser parser, BlockingQueue queue) {
      this.parser = parser;
      this.queue = queue;
      this.droppedPackets = new AtomicLong(0L);
      this.totalPackets = new AtomicLong(0L);
   }

   public void process(DatagramPacket packet) throws Exception {
      long total = this.totalPackets.incrementAndGet();
      boolean droppedPacket = false;

      ParseResult result;
      try {
         List records = this.parser.parse((ByteBuf)packet.content(), (InetSocketAddress)packet.recipient(), (InetSocketAddress)packet.sender());
         result = new ParseResult(records);
      } catch (OnRecordErrorException var8) {
         result = new ParseResult(var8);
      }

      if (!this.queue.offer(result)) {
         droppedPacket = true;
         long dropped = this.droppedPackets.incrementAndGet();
         if (dropped % 1000L == 0L) {
            LOG.info("Could not add packet to queue, dropped {} of {} packets", dropped, total);
         }
      }

      if (!droppedPacket && total % 1000L == 0L) {
         LOG.info("Consumed {} total packets", total);
      }

   }
}
