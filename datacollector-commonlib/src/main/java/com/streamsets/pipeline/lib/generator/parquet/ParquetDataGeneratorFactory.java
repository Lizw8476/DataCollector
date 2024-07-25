package com.streamsets.pipeline.lib.generator.parquet;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.config.DestinationParquetCompressionCodec;
import com.streamsets.pipeline.config.DestinationParquetFormatVersion;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.util.AvroSchemaHelper;
import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.apache.parquet.hadoop.ParquetWriter;
import org.apache.parquet.schema.MessageType;
import org.apache.parquet.schema.MessageTypeParser;

public class ParquetDataGeneratorFactory extends DataGeneratorFactory {
   public static final Map CONFIGS = new HashMap();
   public static final Set MODES = ImmutableSet.of();
   private static final String KEY_PREFIX = "parquet.";
   public static final String SCHEMA_SOURCE_KEY = "parquet.schemaSource";
   public static final String SCHEMA_SOURCE_DEFAULT = "INFER";
   public static final String SCHEMA_SUBJECT_KEY = "parquet.subject";
   public static final String SCHEMA_SUBJECT_DEFAULT = "";
   public static final String COMPRESSION_CODEC_KEY = "parquet.compressionCodec";
   public static final String COMPRESSION_CODEC_DEFAULT;
   public static final String COMPRESSION_CODEC_DEFAULT_CONSTANT = "UNCOMPRESSED";
   public static final String FORMAT_VERSION_KEY = "parquet.formatVersion";
   public static final String FORMAT_VERSION_DEFAULT;
   public static final String FORMAT_VERSION_DEFAULT_CONSTANT = "PARQUET_1_0";
   public static final String ROW_GROUP_SIZE_KEY = "parquet.rowGroupSize";
   public static final String ROW_GROUP_SIZE_DEFAULT;
   public static final String ROW_GROUP_SIZE_DEFAULT_EL = "${128 * MiB}";
   public static final String PAGE_SIZE_KEY = "parquet.pageSize";
   public static final String PAGE_SIZE_DEFAULT;
   public static final String PAGE_SIZE_DEFAULT_EL = "${1 * MiB}";
   public static final String MAX_PADDING_SIZE_KEY = "parquet.maxPaddingSize";
   public static final String MAX_PADDING_SIZE_DEFAULT;
   public static final String MAX_PADDING_SIZE_DEFAULT_EL = "${8 * MiB}";
   public static final String DICTIONARY_ENCODING_KEY = "parquet.dictionaryEncoding";
   public static final String DICTIONARY_ENCODING_DEFAULT;
   public static final String DICTIONARY_ENCODING_DEFAULT_CONSTANT = "true";
   public static final String DICTIONARY_PAGE_SIZE_KEY = "parquet.dictionaryPageSize";
   public static final String DICTIONARY_PAGE_SIZE_DEFAULT;
   public static final String DICTIONARY_PAGE_SIZE_DEFAULT_EL = "${1 * MiB}";
   public static final String NULLABLE_FIELDS_KEY = "parquet.nullableFields";
   public static final String NULLABLE_FIELDS_DEFAULT = "true";
   public static final Set<String> OPTIONAL_KEYS;
   private final DestinationParquetSchemaSource destinationParquetSchemaSource;
   private final String schemaSubject;
   private MessageType parquetSchema;
   private boolean nullableFields;
   private final Map optional = new HashMap();

   public ParquetDataGeneratorFactory(DataFactory.Settings settings) {
      super(settings);
      this.destinationParquetSchemaSource = (DestinationParquetSchemaSource)settings.getConfig("parquet.schemaSource");
      this.schemaSubject = (String)settings.getConfig("parquet.subject");
      if (settings.getConfig("parquet.schemaSource") == DestinationParquetSchemaSource.INLINE) {
         this.parquetSchema = MessageTypeParser.parseMessageType(this.schemaSubject);
      }

      if (settings.getConfig("parquet.schemaSource") == DestinationParquetSchemaSource.INFER) {
         this.nullableFields = (Boolean)settings.getConfig("parquet.nullableFields");
      }

      this.buildOptional(settings);
   }

   public DataGenerator getGenerator(OutputStream os) throws IOException {
      return new ParquetDataGenerator(this.destinationParquetSchemaSource, this.parquetSchema, new HashMap(), null, this.schemaSubject, this.nullableFields, 0, os, this.optional);
   }

   private void buildOptional(DataFactory.Settings settings) {
      OPTIONAL_KEYS.forEach((key) -> {
         if (!settings.getConfig(key).equals(CONFIGS.get(key))) {
            this.optional.put(key, settings.getConfig(key));
         }

      });
   }

   static {
      COMPRESSION_CODEC_DEFAULT = ParquetWriter.DEFAULT_COMPRESSION_CODEC_NAME.name();
      FORMAT_VERSION_DEFAULT = ParquetWriter.DEFAULT_WRITER_VERSION.name();
      ROW_GROUP_SIZE_DEFAULT = Integer.toString(134217728);
      PAGE_SIZE_DEFAULT = Integer.toString(1048576);
      MAX_PADDING_SIZE_DEFAULT = Integer.toString(8388608);
      DICTIONARY_ENCODING_DEFAULT = Boolean.toString(true);
      DICTIONARY_PAGE_SIZE_DEFAULT = Integer.toString(1048576);
      OPTIONAL_KEYS = ImmutableSet.of("parquet.compressionCodec", "parquet.formatVersion", "parquet.rowGroupSize", "parquet.pageSize", "parquet.maxPaddingSize", "parquet.dictionaryEncoding", new String[]{"parquet.dictionaryPageSize"});
      CONFIGS.put("parquet.schemaSource", DestinationParquetSchemaSource.valueOf("INFER"));
      CONFIGS.put("parquet.subject", "");
      CONFIGS.put("parquet.nullableFields", Boolean.parseBoolean("true"));
      CONFIGS.put("parquet.compressionCodec", DestinationParquetCompressionCodec.valueOf(COMPRESSION_CODEC_DEFAULT).getCompressionCodecName());
      CONFIGS.put("parquet.formatVersion", DestinationParquetFormatVersion.valueOf(FORMAT_VERSION_DEFAULT).getWriterVersion());
      CONFIGS.put("parquet.rowGroupSize", ROW_GROUP_SIZE_DEFAULT);
      CONFIGS.put("parquet.pageSize", PAGE_SIZE_DEFAULT);
      CONFIGS.put("parquet.maxPaddingSize", MAX_PADDING_SIZE_DEFAULT);
      CONFIGS.put("parquet.dictionaryEncoding", Boolean.parseBoolean(DICTIONARY_ENCODING_DEFAULT));
      CONFIGS.put("parquet.dictionaryPageSize", DICTIONARY_PAGE_SIZE_DEFAULT);
   }
}
