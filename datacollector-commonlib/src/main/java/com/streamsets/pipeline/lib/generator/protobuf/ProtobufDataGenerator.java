package com.streamsets.pipeline.lib.generator.protobuf;

import com.google.protobuf.Descriptors;
import com.google.protobuf.DynamicMessage;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.util.ProtobufTypeUtil;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Map;

public class ProtobufDataGenerator implements DataGenerator {
   private final OutputStream outputStream;
   private final Descriptors.Descriptor descriptor;
   private final boolean isDelimited;
   private boolean closed;
   private final Map messageTypeToExtensionMap;
   private final Map defaultValueMap;

   public ProtobufDataGenerator(OutputStream outputStream, Descriptors.Descriptor descriptor, Map messageTypeToExtensionMap, Map defaultValueMap, boolean isDelimited) {
      this.outputStream = outputStream;
      this.descriptor = descriptor;
      this.messageTypeToExtensionMap = messageTypeToExtensionMap;
      this.defaultValueMap = defaultValueMap;
      this.isDelimited = isDelimited;
   }

   public void write(Record record) throws IOException, DataGeneratorException {
      if (this.closed) {
         throw new IOException("generator has been closed");
      } else {
         DynamicMessage message = ProtobufTypeUtil.sdcFieldToProtobufMsg(record, this.descriptor, this.messageTypeToExtensionMap, this.defaultValueMap);
         if (this.isDelimited) {
            message.writeDelimitedTo(this.outputStream);
         } else {
            message.writeTo(this.outputStream);
         }

      }
   }

   public void flush() throws IOException {
      if (this.closed) {
         throw new IOException("generator has been closed");
      } else {
         this.outputStream.flush();
      }
   }

   public void close() throws IOException {
      this.closed = true;
      this.outputStream.close();
   }
}
