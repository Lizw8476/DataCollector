package com.streamsets.pipeline.stage.processor.schemagen.generators;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.generator.avro.AvroSchemaGenerator;
import com.streamsets.pipeline.stage.processor.schemagen.config.AvroSchemaGeneratorConfig;
import com.streamsets.pipeline.stage.processor.schemagen.config.SchemaGeneratorConfig;
import com.streamsets.pipeline.stage.processor.schemagen.config.SpecificSchemaGeneratorConfig;
import java.util.List;
import java.util.Map;

public class AvroProcessorSchemaGenerator extends SchemaGenerator {
   protected Map defaultValuesForTypes;
   protected SpecificSchemaGeneratorConfig specificConfiguration;

   public List init(SchemaGeneratorConfig config, Stage.Context context) {
      List issues = super.init(config, context);
      this.specificConfiguration = config.avroSchemaGeneratorConfig;
      this.initDefaultValues(issues, context);
      return issues;
   }

   protected void initDefaultValues(List issues, Stage.Context context) {
      try {
         this.defaultValuesForTypes = AvroSchemaGenerator.initDefaultValues(((AvroSchemaGeneratorConfig)this.specificConfiguration).avroDefaultTypes);
      } catch (StageException var4) {
         issues.add(context.createConfigIssue("AVRO", "config.avroDefaultTypes", var4.getErrorCode(), new Object[]{var4.getMessage()}));
      }

   }

   public String generateSchema(Record record) throws OnRecordErrorException {
      com.streamsets.pipeline.lib.generator.avro.AvroSchemaGeneratorConfig config = new com.streamsets.pipeline.lib.generator.avro.AvroSchemaGeneratorConfig(super.getConfig().schemaName, this.specificConfiguration.avroDoc, this.specificConfiguration.avroNamespace, this.specificConfiguration.avroNullableFields, this.specificConfiguration.avroExpandTypes, this.specificConfiguration.precisionAttribute, this.specificConfiguration.defaultPrecision, this.specificConfiguration.scaleAttribute, this.specificConfiguration.defaultScale, this.specificConfiguration.avroDefaultNullable, this.defaultValuesForTypes);
      return AvroSchemaGenerator.generate(record, config);
   }
}
