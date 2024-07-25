package com.streamsets.pipeline.lib.udp;

import io.netty.channel.socket.DatagramPacket;
import java.net.InetSocketAddress;

public class UDPMessage {
   private final int type;
   private final long received;
   private final DatagramPacket datagram;

   public UDPMessage(int type, long received, DatagramPacket datagram) {
      this.type = type;
      this.received = received;
      this.datagram = datagram;
   }

   public int getType() {
      return this.type;
   }

   public long getReceived() {
      return this.received;
   }

   public DatagramPacket getDatagram() {
      return this.datagram;
   }

   public String toString() {
      return "UDPMessage{type=" + this.type + ", received=" + this.received + ", datagram.sender=" + ((InetSocketAddress)this.datagram.sender()).getAddress().getHostAddress() + ((InetSocketAddress)this.datagram.sender()).getPort() + ", datagram.recipient=" + ((InetSocketAddress)this.datagram.recipient()).getAddress().getHostAddress() + ((InetSocketAddress)this.datagram.recipient()).getPort() + '}';
   }
}
