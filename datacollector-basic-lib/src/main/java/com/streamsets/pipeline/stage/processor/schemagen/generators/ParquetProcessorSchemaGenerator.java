package com.streamsets.pipeline.stage.processor.schemagen.generators;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.util.AvroTypeUtilInterface;
import com.streamsets.pipeline.stage.processor.schemagen.config.SchemaGeneratorConfig;
import java.util.Collections;
import java.util.List;
import org.apache.avro.Schema;
import org.apache.parquet.avro.AvroSchemaConverter;

public class ParquetProcessorSchemaGenerator extends AvroProcessorSchemaGenerator {
   public List init(SchemaGeneratorConfig config, Stage.Context context) {
      List issues = super.init(config, context);
      this.specificConfiguration = config.parquetSchemaGeneratorConfig;
      return issues;
   }

   protected void initDefaultValues(List issues, Stage.Context context) {
      this.defaultValuesForTypes = Collections.emptyMap();
   }

   public String generateSchema(Record record) throws OnRecordErrorException {
      String generatedSchema = super.generateSchema(record);
      Schema avroSchema = AvroTypeUtilInterface.parseSchema(generatedSchema);
      return (new AvroSchemaConverter()).convert(avroSchema).toString();
   }
}
