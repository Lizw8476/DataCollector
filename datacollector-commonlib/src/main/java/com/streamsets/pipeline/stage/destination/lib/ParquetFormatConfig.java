package com.streamsets.pipeline.stage.destination.lib;

import com.google.common.collect.ImmutableMap;
import com.hadoop.compression.lzo.LzopCodec;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.DestinationParquetCompressionCodec;
import com.streamsets.pipeline.config.DestinationParquetFormatVersion;
import com.streamsets.pipeline.lib.el.DataUnitsEL;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactoryBuilder;
import com.streamsets.pipeline.lib.generator.parquet.DestinationParquetSchemaSource;
import com.streamsets.pipeline.lib.generator.parquet.ParquetDataGeneratorFactory;
import com.streamsets.pipeline.stage.common.DataFormatErrors;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ParquetFormatConfig {
   private static final Logger LOG = LoggerFactory.getLogger(ParquetFormatConfig.class);
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "INFER",
      label = "Parquet Schema Location",
      description = "Where to load the Parquet Schema from.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(DestinationParquetSchemaSourceChooserValues.class)
   public DestinationParquetSchemaSource schemaSource;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Nullable Fields",
      defaultValue = "true",
      description = "If set to true all schema fields will be created as unions allowing null values",
      displayPosition = 11,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "schemaSource",
      triggeredByValue = {"INFER"}
   )
   public boolean nullableFields;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "Parquet Schema",
      description = "Overrides the schema included in the data (if any). Optionally use the runtime:loadResource function to use a schema stored in a file",
      displayPosition = 12,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "schemaSource",
      triggeredByValue = {"INLINE"},
      mode = Mode.JSON
   )
   public String schemaSubject;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UNCOMPRESSED",
      label = "Parquet Compression Codec",
      description = "The compression algorithm used to compress pages",
      displayPosition = 13,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(DestinationParquetCompressionCodecChooserValues.class)
   public DestinationParquetCompressionCodec compressionCodec = DestinationParquetCompressionCodec.valueOf("UNCOMPRESSED");
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "PARQUET_1_0",
      label = "Parquet Format Version",
      description = "Parquet file format version",
      displayPosition = 14,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(DestinationParquetFormatVersionChooserValues.class)
   public DestinationParquetFormatVersion formatVersion = DestinationParquetFormatVersion.valueOf("PARQUET_1_0");
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Parquet Row Group Size (bytes)",
      defaultValue = "${128 * MiB}",
      description = "The maximum size of a row group being buffered in memory. The size of a row group is defined by the batch size but can be limited with this option to restrict the memory usage when writing. Larger values will improve the IO when reading but consume more memory when writing.",
      displayPosition = 15,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {DataUnitsEL.class},
      evaluation = Evaluation.IMPLICIT,
      group = "#0"
   )
   public String rowGroupSize;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Parquet Page Size (bytes)",
      defaultValue = "${1 * MiB}",
      description = "The page size is for compression. When reading, each page can be decompressed independently. A block is composed of pages. The page is the smallest unit that must be read fully to access a single record. If this value is too small, the compression will deteriorate.",
      displayPosition = 16,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {DataUnitsEL.class},
      evaluation = Evaluation.IMPLICIT,
      group = "#0"
   )
   public String pageSize;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Parquet Max Padding Size (bytes)",
      defaultValue = "${8 * MiB}",
      description = "Maximum size allowed as padding to align row groups. This is also the minimum size of a row group",
      displayPosition = 17,
      displayMode = DisplayMode.ADVANCED,
      elDefs = {DataUnitsEL.class},
      evaluation = Evaluation.IMPLICIT,
      group = "#0"
   )
   public String maxPaddingSize;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Enable Parquet Dictionary Encoding",
      defaultValue = "true",
      description = "There is one dictionary page per column per row group when dictionary encoding is used",
      displayPosition = 18,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean dictionaryEncoding;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Parquet Dictionary Page Size (bytes)",
      defaultValue = "${1 * MiB}",
      description = "The dictionary page size works like the page size but for dictionary",
      displayPosition = 18,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "dictionaryEncoding",
      triggeredByValue = {"true"},
      elDefs = {DataUnitsEL.class},
      evaluation = Evaluation.IMPLICIT,
      group = "#0"
   )
   public String dictionaryPageSize;
   private final ImmutableMap mandatoryKeyToCallable = ImmutableMap.builder().put("parquet.schemaSource", (Callable)() -> {
      return schemaSource;
   }).put("parquet.subject", (Callable)() -> {
      return schemaSubject;
   }).put("parquet.nullableFields", (Callable)() -> {
      return nullableFields;
   }).build();
   private final Map optionalKeyToCallable = ImmutableMap.builder().put("parquet.compressionCodec", (Callable)() -> {
      return this.compressionCodec.getCompressionCodecName();
   }).put("parquet.formatVersion", (Callable)() -> {
      return this.formatVersion.getWriterVersion();
   }).put("parquet.rowGroupSize", (Callable)() -> {
      return this.rowGroupSize;
   }).put("parquet.pageSize", (Callable)() -> {
      return this.pageSize;
   }).put("parquet.maxPaddingSize", (Callable)() -> {
      return this.maxPaddingSize;
   }).put("parquet.dictionaryEncoding", (Callable)() -> {
      return this.dictionaryEncoding;
   }).put("parquet.dictionaryPageSize", (Callable)() -> {
      return this.dictionaryPageSize;
   }).build();
   private final Map allKeyToCallable;

   public ParquetFormatConfig() {
      this.allKeyToCallable = ImmutableMap.builder().putAll(this.mandatoryKeyToCallable).putAll(this.optionalKeyToCallable).build();
   }

   private boolean checkDependencies(ProtoConfigurableEntity.Context context, List issues) {
      boolean result = true;
      if (this.compressionCodec.equals(DestinationParquetCompressionCodec.LZO)) {
         try {
            new LzopCodec();
         } catch (NoClassDefFoundError var5) {
            LOG.error(DataFormatErrors.DATA_FORMAT_202.getMessage());
            issues.add(context.createConfigIssue(null, null, DataFormatErrors.DATA_FORMAT_202, new Object[0]));
            result = false;
         } catch (Exception var6) {
            LOG.error(DataFormatErrors.DATA_FORMAT_203.getMessage(), var6.getMessage());
            issues.add(context.createConfigIssue(null, null, DataFormatErrors.DATA_FORMAT_203, new Object[]{var6.getMessage()}));
            result = false;
         }
      }

      return result;
   }

   public boolean configure(DataGeneratorFactoryBuilder builder, ProtoConfigurableEntity.Context context, List issues) {
      boolean result = true;

      try {
         Iterator var5 = this.allKeyToCallable.entrySet().iterator();

         while(var5.hasNext()) {
            Map.Entry entry = (Map.Entry)var5.next();
            builder.setConfig((String)entry.getKey(), ((Callable)entry.getValue()).call());
         }
      } catch (Exception var7) {
         LOG.error(DataFormatErrors.DATA_FORMAT_201.getMessage(), var7, var7);
         issues.add(context.createConfigIssue(null, null, DataFormatErrors.DATA_FORMAT_201, new Object[]{var7.toString(), var7}));
         result = false;
      }

      result &= this.checkDependencies(context, issues);
      return result;
   }

   public Map buildOptional() {
      Utils.checkState(this.optionalKeyToCallable.keySet().equals(ParquetDataGeneratorFactory.OPTIONAL_KEYS), "Wrong optional key set");
      Map optional = new HashMap();
      this.optionalKeyToCallable.forEach((key, callable) -> {
         try {
            Object value = ((Callable)callable).call();
            if (!value.equals(ParquetDataGeneratorFactory.CONFIGS.get(key))) {
               optional.put(key, value);
            }

         } catch (Exception var4) {
            throw new StageException(DataFormatErrors.DATA_FORMAT_201, new Object[]{var4});
         }
      });
      return optional;
   }
}
