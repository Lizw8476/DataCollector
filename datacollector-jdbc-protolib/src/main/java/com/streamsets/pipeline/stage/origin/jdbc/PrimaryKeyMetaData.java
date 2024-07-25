package com.streamsets.pipeline.stage.origin.jdbc;

import java.io.IOException;
import java.util.Map;

public class PrimaryKeyMetaData {
   private final Map primaryKeyDescription;
   private final String primaryKeyJson;

   public PrimaryKeyMetaData(Map primaryKeyDescription) throws IOException {
      this.primaryKeyDescription = primaryKeyDescription;
      this.primaryKeyJson = PrimaryKeyWarehouse.MAPPER.writeValueAsString(primaryKeyDescription);
   }

   public Map getPrimaryKeyDescription() {
      return this.primaryKeyDescription;
   }

   public String getPrimaryKeyJson() {
      return this.primaryKeyJson;
   }
}
