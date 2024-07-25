package com.streamsets.pipeline.lib.generator;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.data.DataFormat;
import com.streamsets.pipeline.lib.generator.avro.AvroDataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.binary.BinaryDataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.delimited.DelimitedDataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.json.JsonDataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.parquet.ParquetDataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.protobuf.ProtobufDataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.sdcrecord.SdcRecordDataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.text.TextDataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.wholefile.WholeFileDataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.xml.XmlDataGeneratorFactory;
import java.lang.reflect.Constructor;
import java.util.Map;
import java.util.Set;

public enum DataGeneratorFormat implements DataFormat {
   TEXT(TextDataGeneratorFactory.class, TextDataGeneratorFactory.MODES, TextDataGeneratorFactory.CONFIGS),
   JSON(JsonDataGeneratorFactory.class, JsonDataGeneratorFactory.MODES, JsonDataGeneratorFactory.CONFIGS),
   DELIMITED(DelimitedDataGeneratorFactory.class, DelimitedDataGeneratorFactory.MODES, DelimitedDataGeneratorFactory.CONFIGS),
   XML(XmlDataGeneratorFactory.class, XmlDataGeneratorFactory.MODES, XmlDataGeneratorFactory.CONFIGS),
   SDC_RECORD(SdcRecordDataGeneratorFactory.class, SdcRecordDataGeneratorFactory.MODES, SdcRecordDataGeneratorFactory.CONFIGS),
   AVRO(AvroDataGeneratorFactory.class, AvroDataGeneratorFactory.MODES, AvroDataGeneratorFactory.CONFIGS),
   BINARY(BinaryDataGeneratorFactory.class, BinaryDataGeneratorFactory.MODES, BinaryDataGeneratorFactory.CONFIGS),
   PROTOBUF(ProtobufDataGeneratorFactory.class, ProtobufDataGeneratorFactory.MODES, ProtobufDataGeneratorFactory.CONFIGS),
   WHOLE_FILE(WholeFileDataGeneratorFactory.class, WholeFileDataGeneratorFactory.MODES, WholeFileDataGeneratorFactory.CONFIGS),
   PARQUET(ParquetDataGeneratorFactory.class, ParquetDataGeneratorFactory.MODES, ParquetDataGeneratorFactory.CONFIGS);

   private final Class klass;
   private final Constructor constructor;
   private final Set modes;
   private Map configs;

   private DataGeneratorFormat(Class klass, Set modes, Map configs) {
      this.klass = klass;

      try {
         this.constructor = klass.getConstructor(DataFactory.Settings.class);
         Utils.checkState((this.constructor.getModifiers() & 1) != 0, Utils.formatL("Constructor for DataFactory '{}' must be public", new Object[]{klass.getName()}));
      } catch (Exception var7) {
         throw new RuntimeException(Utils.format("Could not obtain constructor '<init>({})' for DataFactory '{}': {}", new Object[]{DataFactory.Settings.class, klass.getName(), var7.toString()}), var7);
      }

      this.modes = modes;
      this.configs = configs;
   }

   public Set getModes() {
      return this.modes;
   }

   public Map getConfigs() {
      return this.configs;
   }

   public DataGeneratorFactory create(DataFactory.Settings settings) {
      try {
         return (DataGeneratorFactory)this.constructor.newInstance(settings);
      } catch (Exception var4) {
         Throwable cause = var4;
         if (var4.getCause() != null) {
            cause = var4.getCause();
         }

         throw new RuntimeException(Utils.format("Could not create DataFactory instance for '{}': {}", new Object[]{this.klass.getName(), ((Throwable)cause).toString()}), (Throwable)cause);
      }
   }

   // $FF: synthetic method
   private static DataGeneratorFormat[] $values() {
      return new DataGeneratorFormat[]{TEXT, JSON, DELIMITED, XML, SDC_RECORD, AVRO, BINARY, PROTOBUF, WHOLE_FILE, PARQUET};
   }
}
