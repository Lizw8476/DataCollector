package com.streamsets.pipeline.lib.parser.protobuf;

import com.google.protobuf.Descriptors;
import com.google.protobuf.ExtensionRegistry;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.util.ProtobufTypeUtil;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public class ProtobufDataParserFactory extends DataParserFactory {
   public static final Map CONFIGS;
   public static final Set MODES;
   private final String protoDescriptorFile;
   private final String messageType;
   private final Descriptors.Descriptor descriptor;
   private final Map messageTypeToExtensionMap;
   private final ExtensionRegistry extensionRegistry;
   private final Map defaultValueMap;
   private final boolean isDelimited;

   public ProtobufDataParserFactory(DataFactory.Settings settings) throws StageException {
      super(settings);
      this.protoDescriptorFile = (String)settings.getConfig("protobuf.proto.descriptor.file");
      this.messageType = (String)settings.getConfig("protobuf.message.type");
      this.isDelimited = (Boolean)settings.getConfig("protobuf.delimited");
      this.messageTypeToExtensionMap = new HashMap();
      this.defaultValueMap = new HashMap();
      this.descriptor = ProtobufTypeUtil.getDescriptor(settings.getContext(), this.protoDescriptorFile, this.messageType, this.messageTypeToExtensionMap, this.defaultValueMap);
      this.extensionRegistry = ExtensionRegistry.newInstance();
      Iterator var2 = this.messageTypeToExtensionMap.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry e = (Map.Entry)var2.next();
         Set value = (Set)e.getValue();
         Iterator var5 = value.iterator();

         while(var5.hasNext()) {
            Descriptors.FieldDescriptor f = (Descriptors.FieldDescriptor)var5.next();
            this.extensionRegistry.add(f);
         }
      }

   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      try {
         return new ProtobufDataParser(this.getSettings().getContext(), id, this.descriptor, this.messageTypeToExtensionMap, this.extensionRegistry, is, offset, this.getSettings().getOverRunLimit(), this.isDelimited);
      } catch (Descriptors.DescriptorValidationException | IOException var5) {
         throw new DataParserException(com.streamsets.pipeline.lib.parser.Errors.DATA_PARSER_01, new Object[]{var5.toString(), var5});
      }
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      throw new UnsupportedOperationException();
   }

   static {
      Map configs = new HashMap();
      configs.put("protobuf.proto.descriptor.file", "");
      configs.put("protobuf.message.type", "");
      configs.put("protobuf.delimited", true);
      CONFIGS = Collections.unmodifiableMap(configs);
      MODES = ImmutableSet.of();
   }
}
