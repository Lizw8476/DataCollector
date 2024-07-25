package com.streamsets.pipeline.lib.generator.parquet;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.generator.avro.AvroSchemaGenerator;
import com.streamsets.pipeline.lib.generator.avro.AvroSchemaGeneratorConfig;
import com.streamsets.pipeline.lib.util.AvroTypeUtilInterface;
import java.util.Collections;
import java.util.Map;
import org.apache.avro.Schema;

public class ParquetSchemaGenerator {
   private static final String DEFAULT_SCHEMA_NAME = "StreamSets";
   private static final String DEFAULT_AVRO_DOC = "Doc";
   private static final String DEFAULT_AVRO_NAMESPACE = "Namespace";
   private static final boolean DEFAULT_NULLABLE_FIELDS = false;
   private static final boolean DEFAULT_EXPAND_TYPES = false;
   private static final String DEFAULT_PRECISION_ATTRIBUTE = "precision";
   private static final int DEFAULT_DEFAULT_PRECISION = -1;
   private static final String DEFAULT_SCALE_ATTRIBUTE = "scale";
   private static final int DEFAULT_DEFAULT_SCALE = -1;
   private static final boolean DEFAULT_DEFAULT_NULLABLE = true;
   private static final Map DEFAULT_DEFAULT_VALUES_FOR_TYPES = Collections.emptyMap();

   private ParquetSchemaGenerator() {
   }

   public static Schema generate(Record record) {
      AvroSchemaGeneratorConfig config = new AvroSchemaGeneratorConfig("StreamSets", "Doc", "Namespace", false, false, "precision", -1, "scale", -1, true, DEFAULT_DEFAULT_VALUES_FOR_TYPES);
      return generate(record, config);
   }

   public static Schema generate(Record record, AvroSchemaGeneratorConfig config) throws OnRecordErrorException {
      String generatedSchema = AvroSchemaGenerator.generate(record, config);
      return AvroTypeUtilInterface.parseSchema(generatedSchema);
   }
}
