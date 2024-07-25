package com.streamsets.pipeline.lib.pulsar.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.List;
import org.apache.pulsar.client.api.Schema;

public class PulsarSchemaRegistryProducerConfig extends PulsarSchemaRegistryConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NO_SCHEMA",
      label = "Schema",
      description = "Schema to use. Avro or String schemas are supported.",
      group = "SCHEMA",
      displayPosition = 50
   )
   @ValueChooserModel(PulsarSchemaProducerChooserValues.class)
   public PulsarSchemaProducerValues schemaConfiguration;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Header Attribute",
      defaultValue = "avroSchema",
      description = "Record header attribute where the schema is defined. You can use a processor to add the schema to header attributes.",
      displayPosition = 80,
      group = "SCHEMA",
      dependencies = {@Dependency(
   configName = "schemaConfiguration",
   triggeredByValues = {"RECORD_SCHEMA"}
)}
   )
   public String headerAttributeWithSchema;

   public PulsarSchemaRegistryProducerConfig() {
      this.schemaConfiguration = PulsarSchemaProducerValues.NO_SCHEMA;
   }

   public void schemaInit(List issues, Stage.Context context) {
      super.schemaInit(this.schemaConfiguration.name(), issues, context);
   }

   protected Schema getSchemaFromStageConfig() throws StageException {
      Schema schema;
      switch (this.schemaConfiguration) {
         case NO_SCHEMA:
            schema = Schema.BYTES;
            break;
         case AUTO_SCHEMA:
            schema = Schema.AUTO_PRODUCE_BYTES();
            break;
         case USER_SCHEMA:
            schema = this.schemaFromSchemaInfo();
            break;
         case RECORD_SCHEMA:
            schema = null;
            break;
         default:
            throw new StageException(PulsarErrors.PULSAR_25, new Object[]{this.schemaConfiguration.name()});
      }

      return schema;
   }

   public Schema getSchemaFromRecord(Record currentRecord) throws StageException {
      String avroDefinition = currentRecord.getHeader().getAttribute(this.headerAttributeWithSchema);
      return this.schemaFromAvroDefinition(avroDefinition);
   }

   protected boolean isSchemaInfoTypeSupported() {
      return this.schemaInfoType.equals("STRING") || this.schemaInfoType.equals("AVRO");
   }
}
