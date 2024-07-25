package com.streamsets.pipeline.lib.pulsar.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.pulsar.client.api.Schema;
import org.apache.pulsar.client.api.schema.SchemaDefinition;
import org.apache.pulsar.client.impl.schema.SchemaDefinitionBuilderImpl;
import org.apache.pulsar.shade.com.fasterxml.jackson.core.JsonProcessingException;
import org.apache.pulsar.shade.com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pulsar.shade.com.fasterxml.jackson.databind.ObjectReader;

public abstract class PulsarSchemaRegistryConfig {
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      mode = Mode.JSON,
      description = "Definition of the schema",
      label = "Schema Info",
      displayPosition = 80,
      group = "SCHEMA",
      dependencies = {@Dependency(
   configName = "schemaConfiguration",
   triggeredByValues = {"USER_SCHEMA"}
)},
      defaultValue = "{\n    \"name\": \"primitive-string-schema\",\n    \"type\": \"STRING\",\n    \"schema\": \"\",\n    \"properties\": {}\n}"
   )
   public String userDefinitionSchema;
   protected String schemaInfoType;
   protected String schemaInfoSchema;
   private Schema pulsarSchema;

   public Schema getPulsarSchema() {
      return this.pulsarSchema;
   }

   public void schemaInit(String schemaConfiguration, List issues, Stage.Context context) {
      if (schemaConfiguration.equals("USER_SCHEMA")) {
         ObjectReader reader = (new ObjectMapper()).readerFor(Map.class);

         LinkedHashMap schemaInfoMap;
         try {
            schemaInfoMap = (LinkedHashMap)reader.readValue(this.userDefinitionSchema);
         } catch (JsonProcessingException var8) {
            throw new StageException(PulsarErrors.PULSAR_22, new Object[]{var8.getMessage()});
         }

         this.schemaInfoType = (String)schemaInfoMap.get("type");
         this.schemaInfoSchema = (String)schemaInfoMap.get("schema");
         if (!this.isSchemaInfoTypeSupported()) {
            issues.add(context.createConfigIssue(PulsarGroups.SCHEMA.name(), "pulsarConfig.pulsarSchemaRegistryConfig.userDefinitionSchema", PulsarErrors.PULSAR_23, new Object[]{this.schemaInfoType}));
         }
      }

      try {
         this.pulsarSchema = this.getSchemaFromStageConfig();
      } catch (StageException var7) {
         issues.add(context.createConfigIssue(PulsarGroups.SCHEMA.name(), "pulsarConfig.pulsarSchemaRegistryConfig.schemaConfiguration", PulsarErrors.PULSAR_25, new Object[]{schemaConfiguration}));
      }

   }

   protected abstract boolean isSchemaInfoTypeSupported();

   protected abstract Schema getSchemaFromStageConfig() throws StageException;

   protected Schema schemaFromSchemaInfo() throws StageException {
      Schema schema;
      switch (this.schemaInfoType) {
         case "STRING":
            schema = Schema.STRING;
            break;
         case "AVRO":
            schema = this.schemaFromAvroDefinition(this.schemaInfoSchema);
            break;
         case "JSON":
            schema = this.schemaFromJsonDefinition(this.schemaInfoSchema);
            break;
         default:
            throw new StageException(PulsarErrors.PULSAR_23, new Object[]{this.schemaInfoType});
      }

      return schema;
   }

   protected Schema schemaFromAvroDefinition(String avroDefinition) {
      SchemaDefinition schemaDefinition = (new SchemaDefinitionBuilderImpl()).withJsonDef(avroDefinition).build();
      return Schema.AVRO(schemaDefinition);
   }

   protected Schema schemaFromJsonDefinition(String jsonDefinition) {
      SchemaDefinition schemaDefinition = (new SchemaDefinitionBuilderImpl()).withJsonDef(jsonDefinition).build();
      return Schema.JSON(schemaDefinition);
   }
}
