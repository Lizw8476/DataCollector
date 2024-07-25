package com.streamsets.pipeline.lib.pulsar.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.List;
import org.apache.pulsar.client.api.Schema;

public class PulsarSchemaRegistryConsumerConfig extends PulsarSchemaRegistryConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NO_SCHEMA",
      label = "Schema",
      description = "Schema to use. Avro, String or Json schemas are supported.",
      group = "SCHEMA",
      displayPosition = 50
   )
   @ValueChooserModel(PulsarSchemaConsumerChooserValues.class)
   public PulsarSchemaConsumerValues schemaConfiguration;

   public PulsarSchemaRegistryConsumerConfig() {
      this.schemaConfiguration = PulsarSchemaConsumerValues.NO_SCHEMA;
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
            schema = Schema.AUTO_CONSUME();
            break;
         case USER_SCHEMA:
            schema = this.schemaFromSchemaInfo();
            break;
         default:
            throw new StageException(PulsarErrors.PULSAR_25, new Object[]{this.schemaConfiguration.name()});
      }

      return schema;
   }

   protected boolean isSchemaInfoTypeSupported() {
      return this.schemaInfoType.equals("STRING") || this.schemaInfoType.equals("AVRO") || this.schemaInfoType.equals("JSON");
   }
}
