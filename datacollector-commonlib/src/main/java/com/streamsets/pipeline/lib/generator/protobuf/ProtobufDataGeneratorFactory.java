package com.streamsets.pipeline.lib.generator.protobuf;

import com.google.protobuf.Descriptors;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.util.ProtobufTypeUtil;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class ProtobufDataGeneratorFactory extends DataGeneratorFactory {
   public static final Map CONFIGS;
   public static final Set MODES;
   private final String protoDescriptorFile;
   private final String messageType;
   private final boolean isDelimited;
   private final Descriptors.Descriptor descriptor;
   private final Map messageTypeToExtensionMap;
   private final Map defaultValueMap;

   public ProtobufDataGeneratorFactory(DataFactory.Settings settings) throws StageException {
      super(settings);
      this.protoDescriptorFile = (String)settings.getConfig("protobuf.proto.descriptor.file");
      this.messageType = (String)settings.getConfig("protobuf.message.type");
      this.isDelimited = (Boolean)settings.getConfig("protobuf.delimited");
      this.messageTypeToExtensionMap = new HashMap();
      this.defaultValueMap = new HashMap();
      this.descriptor = ProtobufTypeUtil.getDescriptor(settings.getContext(), this.protoDescriptorFile, this.messageType, this.messageTypeToExtensionMap, this.defaultValueMap);
   }

   public DataGenerator getGenerator(OutputStream os) throws IOException {
      return new ProtobufDataGenerator(os, this.descriptor, this.messageTypeToExtensionMap, this.defaultValueMap, this.isDelimited);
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
