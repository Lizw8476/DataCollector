package com.streamsets.pipeline.lib.udp;

import com.streamsets.pipeline.api.impl.Utils;
import io.netty.buffer.ByteBuf;
import io.netty.channel.socket.DatagramPacket;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;

public class UDPMessageSerializer {
   public static final int MAX_UDP_PACKAGE_SIZE = 65536;
   private final ByRefByteArrayOutputStream baos = new ByRefByteArrayOutputStream();

   public byte[] serialize(UDPMessage message) throws IOException {
      this.baos.reset();
      ObjectOutputStream oos = new ObjectOutputStream(this.baos);
      oos.writeInt(1);
      oos.writeInt(message.getType());
      oos.writeLong(message.getReceived());
      DatagramPacket datagram = message.getDatagram();
      oos.writeUTF(((InetSocketAddress)datagram.sender()).getAddress().getHostAddress());
      oos.writeInt(((InetSocketAddress)datagram.sender()).getPort());
      oos.writeUTF(((InetSocketAddress)datagram.recipient()).getAddress().getHostAddress());
      oos.writeInt(((InetSocketAddress)datagram.recipient()).getPort());
      if (((ByteBuf)datagram.content()).readableBytes() > 65536) {
         throw new IOException(Utils.format("Message size '{}' exceeds maximum size '{}'", new Object[]{this.baos.size(), 65536}));
      } else {
         oos.writeInt(((ByteBuf)datagram.content()).readableBytes());
         ((ByteBuf)datagram.content()).readBytes(oos, ((ByteBuf)datagram.content()).readableBytes());
         oos.close();
         byte[] buffer = new byte[this.baos.size()];
         System.arraycopy(this.baos.getInternalBuffer(), 0, buffer, 0, this.baos.size());
         return buffer;
      }
   }

   static class ByRefByteArrayOutputStream extends ByteArrayOutputStream {
      public byte[] getInternalBuffer() {
         return this.buf;
      }
   }
}
