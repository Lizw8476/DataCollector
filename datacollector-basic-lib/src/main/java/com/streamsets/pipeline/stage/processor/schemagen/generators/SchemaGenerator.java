package com.streamsets.pipeline.stage.processor.schemagen.generators;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.stage.processor.schemagen.config.SchemaGeneratorConfig;
import java.util.Collections;
import java.util.List;

public abstract class SchemaGenerator {
   private SchemaGeneratorConfig config;

   public SchemaGeneratorConfig getConfig() {
      return this.config;
   }

   public List init(SchemaGeneratorConfig config, Stage.Context context) {
      this.config = config;
      return Collections.emptyList();
   }

   public abstract String generateSchema(Record var1) throws OnRecordErrorException;
}
