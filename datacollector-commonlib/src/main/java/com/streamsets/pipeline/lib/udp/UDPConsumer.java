package com.streamsets.pipeline.lib.udp;

import io.netty.channel.socket.DatagramPacket;

public interface UDPConsumer {
   void process(DatagramPacket var1) throws Exception;
}
