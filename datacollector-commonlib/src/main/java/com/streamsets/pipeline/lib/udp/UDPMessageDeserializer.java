package com.streamsets.pipeline.lib.udp;

import com.streamsets.pipeline.api.impl.Utils;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.socket.DatagramPacket;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.net.InetSocketAddress;

public class UDPMessageDeserializer {
   public UDPMessage deserialize(byte[] buffer) throws IOException {
      ByteArrayInputStream bais = new ByteArrayInputStream(buffer);
      ObjectInputStream ois = new ObjectInputStream(bais);
      int version = ois.readInt();
      if (version == 1) {
         int type = ois.readInt();
         long received = ois.readLong();
         String address = ois.readUTF();
         int port = ois.readInt();
         InetSocketAddress sender = new InetSocketAddress(address, port);
         address = ois.readUTF();
         port = ois.readInt();
         InetSocketAddress receiver = new InetSocketAddress(address, port);
         int dataLen = ois.readInt();
         byte[] data = new byte[dataLen];
         ois.readFully(data);
         ois.close();
         ByteBuf byteBuf = Unpooled.wrappedBuffer(data);
         DatagramPacket datagram = new DatagramPacket(byteBuf, receiver, sender);
         return new UDPMessage(type, received, datagram);
      } else {
         throw new IOException(Utils.format("Unsupported version '{}'", new Object[]{version}));
      }
   }
}
