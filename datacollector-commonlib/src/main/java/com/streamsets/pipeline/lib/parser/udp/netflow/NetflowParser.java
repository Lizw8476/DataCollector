package com.streamsets.pipeline.lib.parser.udp.netflow;

import com.google.common.cache.Cache;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.parser.net.netflow.BaseNetflowMessage;
import com.streamsets.pipeline.lib.parser.net.netflow.Errors;
import com.streamsets.pipeline.lib.parser.net.netflow.NetflowCommonDecoder;
import com.streamsets.pipeline.lib.parser.net.netflow.OutputValuesMode;
import com.streamsets.pipeline.lib.parser.net.netflow.v9.NetflowV9Decoder;
import com.streamsets.pipeline.lib.parser.udp.AbstractParser;
import io.netty.buffer.ByteBuf;
import java.net.InetSocketAddress;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public class NetflowParser extends AbstractParser {
   private final AtomicLong recordId = new AtomicLong(0L);
   private final OutputValuesMode outputValuesMode;
   private final Cache flowSetTemplateCache;

   public NetflowParser(ProtoConfigurableEntity.Context context, OutputValuesMode outputValuesMode, int maxTemplateCacheSize, int templateCacheTimeoutMs) {
      super(context);
      this.outputValuesMode = outputValuesMode;
      this.flowSetTemplateCache = NetflowV9Decoder.buildTemplateCache(maxTemplateCacheSize, templateCacheTimeoutMs);
   }

   public Record buildRecord(BaseNetflowMessage message) {
      Record record = this.context.createRecord(message.getReaderId() + "::" + this.recordId.getAndIncrement());
      message.populateRecord(record);
      return record;
   }

   public List parse(ByteBuf buf, InetSocketAddress recipient, InetSocketAddress sender) throws OnRecordErrorException {
      int packetLength = buf.readableBytes();
      if (packetLength < 4) {
         throw new OnRecordErrorException(Errors.NETFLOW_01, new Object[]{Utils.format("Packet must be at least 4 bytes, was: {}", new Object[]{packetLength})});
      } else {
         List messages = new LinkedList();
         List records = new LinkedList();
         NetflowCommonDecoder decoder = new NetflowCommonDecoder(this.outputValuesMode, () -> {
            return this.flowSetTemplateCache;
         });
         decoder.decodeStandaloneBuffer(buf, messages, sender, recipient);
         Iterator var8 = messages.iterator();

         while(var8.hasNext()) {
            BaseNetflowMessage message = (BaseNetflowMessage)var8.next();
            records.add(this.buildRecord(message));
         }

         return records;
      }
   }
}
