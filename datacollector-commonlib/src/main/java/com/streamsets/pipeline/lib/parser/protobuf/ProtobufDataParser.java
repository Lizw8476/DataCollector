package com.streamsets.pipeline.lib.parser.protobuf;

import com.google.protobuf.Descriptors;
import com.google.protobuf.DynamicMessage;
import com.google.protobuf.ExtensionRegistry;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.io.OverrunInputStream;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.util.ProtobufTypeUtil;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

public class ProtobufDataParser extends AbstractDataParser {
   private static final String OFFSET_SEPARATOR = "::";
   private boolean eof;
   private final ProtoConfigurableEntity.Context context;
   private final DynamicMessage.Builder builder;
   private final OverrunInputStream inputStream;
   private final String messageId;
   private final Descriptors.Descriptor descriptor;
   private final Map messageTypeToExtensionMap;
   private final ExtensionRegistry extensionRegistry;
   private final boolean isDelimited;

   public ProtobufDataParser(ProtoConfigurableEntity.Context context, String messageId, Descriptors.Descriptor descriptor, Map messageTypeToExtensionMap, ExtensionRegistry extensionRegistry, InputStream inputStream, String readerOffset, int maxObjectLength, boolean isDelimited) throws IOException, Descriptors.DescriptorValidationException, DataParserException {
      this.context = context;
      this.inputStream = new OverrunInputStream(inputStream, maxObjectLength, true);
      this.messageId = messageId;
      this.messageTypeToExtensionMap = messageTypeToExtensionMap;
      this.extensionRegistry = extensionRegistry;
      this.descriptor = descriptor;
      this.builder = DynamicMessage.newBuilder(descriptor);
      this.isDelimited = isDelimited;
      if (readerOffset != null && !readerOffset.isEmpty() && !readerOffset.equals("0")) {
         int offset = Integer.parseInt(readerOffset);
         this.inputStream.skip((long)offset);
      }

   }

   public Record parse() throws IOException, DataParserException {
      long pos = this.inputStream.getPos();
      this.inputStream.resetCount();
      if (!this.isDelimited) {
         if (this.eof) {
            return null;
         }

         this.builder.mergeFrom(this.inputStream, this.extensionRegistry);
         this.eof = true;
      } else if (!this.builder.mergeDelimitedFrom(this.inputStream, this.extensionRegistry)) {
         this.eof = true;
         return null;
      }

      DynamicMessage message = this.builder.build();
      this.builder.clear();
      Record record = this.context.createRecord(this.messageId + "::" + pos);
      record.set(ProtobufTypeUtil.protobufToSdcField(record, "", this.descriptor, this.messageTypeToExtensionMap, message));
      return record;
   }

   public String getOffset() throws DataParserException {
      return this.eof ? String.valueOf(-1) : String.valueOf(this.inputStream.getPos());
   }

   public void close() throws IOException {
   }
}
