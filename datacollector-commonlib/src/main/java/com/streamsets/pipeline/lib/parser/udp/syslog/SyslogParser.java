package com.streamsets.pipeline.lib.parser.udp.syslog;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.parser.net.syslog.SyslogDecoder;
import com.streamsets.pipeline.lib.parser.net.syslog.SyslogMessage;
import com.streamsets.pipeline.lib.parser.udp.AbstractParser;
import io.netty.buffer.ByteBuf;
import java.net.InetSocketAddress;
import java.nio.charset.Charset;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

public class SyslogParser extends AbstractParser {
   private final Charset charset;
   private long recordId = 0L;

   public SyslogParser(ProtoConfigurableEntity.Context context, Charset charset) {
      super(context);
      this.charset = charset;
   }

   public Record buildRecord(SyslogMessage message) {
      Record record = this.context.createRecord(this.generateRecordId(message.getSenderAddress()));
      message.populateRecord(record);
      return record;
   }

   public List parse(ByteBuf buf, InetSocketAddress recipient, InetSocketAddress sender) throws OnRecordErrorException {
      List records = new LinkedList();
      List messages = new LinkedList();

      try {
         (new SyslogDecoder(this.charset)).decodeStandaloneBuffer(buf, messages, sender, recipient);
         Iterator var6 = messages.iterator();

         while(var6.hasNext()) {
            SyslogMessage message = (SyslogMessage)var6.next();
            records.add(this.buildRecord(message));
         }

         return records;
      } catch (OnRecordErrorException var8) {
         Record record = this.context.createRecord(this.generateRecordId(sender));
         record.set(Field.create(buf.toString(this.charset)));
         throw new OnRecordErrorException(record, var8.getErrorCode(), var8.getParams());
      }
   }

   private String generateRecordId(InetSocketAddress sender) {
      String senderHost = SyslogDecoder.resolveHostAddressString(sender);
      return this.generateRecordId(senderHost + ":" + sender.getPort());
   }

   private String generateRecordId(String sender) {
      return sender + "::" + this.recordId++;
   }
}
