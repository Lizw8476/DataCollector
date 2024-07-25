package com.streamsets.pipeline.lib.parser.udp;

import com.google.common.io.ByteStreams;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.DatagramMode;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.udp.UDPMessage;
import com.streamsets.pipeline.lib.udp.UDPMessageDeserializer;
import io.netty.buffer.ByteBuf;
import io.netty.channel.socket.DatagramPacket;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.util.LinkedList;
import java.util.Queue;

public class DatagramParser extends AbstractDataParser {
   public static final String PREFIX = "udp.";
   public static final String RECEIVED = "udp.received";
   private static final UDPMessageDeserializer UDP_MESSAGE_DESERIALIZER = new UDPMessageDeserializer();
   private final InputStream is;
   private final AbstractParser datagramParser;
   private final DatagramMode datagramMode;
   private boolean parsed = false;
   private Queue queue = null;
   private UDPMessage udpMessage = null;

   public DatagramParser(InputStream is, DatagramMode datagramMode, AbstractParser datagramParser) {
      this.is = is;
      this.datagramMode = datagramMode;
      this.datagramParser = datagramParser;
   }

   public Record parse() throws IOException, DataParserException {
      if (!this.parsed) {
         byte[] bytes = ByteStreams.toByteArray(this.is);
         this.udpMessage = UDP_MESSAGE_DESERIALIZER.deserialize(bytes);
         DatagramPacket datagram = this.udpMessage.getDatagram();
         this.validateMessageType(this.udpMessage.getType());
         this.queue = new LinkedList();

         try {
            this.queue.addAll(this.datagramParser.parse((ByteBuf)datagram.content(), (InetSocketAddress)datagram.recipient(), (InetSocketAddress)datagram.sender()));
         } catch (OnRecordErrorException var4) {
            throw new DataParserException(var4.getErrorCode(), new Object[]{var4.getMessage()});
         }

         this.parsed = true;
      }

      if (this.queue.isEmpty()) {
         return null;
      } else {
         Record record = (Record)this.queue.poll();
         record.getHeader().setAttribute("udp.received", String.valueOf(this.udpMessage.getReceived()));
         return record;
      }
   }

   private void validateMessageType(int type) throws DataParserException {
      boolean valid = true;
      switch (type) {
         case 1:
            if (this.datagramMode != DatagramMode.SYSLOG) {
               valid = false;
            }
            break;
         case 2:
            if (this.datagramMode != DatagramMode.NETFLOW) {
               valid = false;
            }
            break;
         case 3:
            if (this.datagramMode != DatagramMode.COLLECTD) {
               valid = false;
            }
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected UDP Message type {}", new Object[]{type}));
      }

      if (!valid) {
         throw new DataParserException(Errors.DATAGRAM_00, new Object[]{this.datagramMode.getLabel(), this.getLabelForType(type)});
      }
   }

   private Object getLabelForType(int type) {
      switch (type) {
         case 1:
            return DatagramMode.SYSLOG.name();
         case 2:
            return DatagramMode.NETFLOW.name();
         case 3:
            return DatagramMode.COLLECTD.name();
         default:
            throw new IllegalStateException(Utils.format("Unexpected UDP Message type {}", new Object[]{type}));
      }
   }

   public String getOffset() {
      return String.valueOf("null");
   }

   public void close() throws IOException {
      this.is.close();
   }
}
