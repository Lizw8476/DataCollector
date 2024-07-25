package com.streamsets.pipeline.stage.bigquery.enterprise.destination.triggers;

import com.google.common.base.Preconditions;
import com.streamsets.stage.config.definitions.DataLoadingConfigs;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.triggers.MergeGenerator;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import java.util.Map;
import java.util.Set;

public class BigQueryMergeGenerator extends MergeGenerator {
   public static Builder builder() {
      return new Builder();
   }

   protected BigQueryMergeGenerator(DataLoadingConfigs configs, Map tablesKeyColumns, Set insertOps, Set updateOps, Set deleteOps) {
      super(configs, tablesKeyColumns, insertOps, updateOps, deleteOps);
   }

   public String getTableName(TableDef tableDef) {
      return SqlSchemaUtils.getEntityName(tableDef.getName(), tableDef.isCaseSensitive());
   }

   public String getEntityName(String name, boolean upperCaseSchema) {
      return SqlSchemaUtils.getEntityName(name, upperCaseSchema);
   }

   public static class Builder extends MergeGenerator.Builder {
      public BigQueryMergeGenerator build() {
         Preconditions.checkNotNull(this.configs, "configs cannot be NULL");
         return new BigQueryMergeGenerator(this.configs, this.tablesKeyColumns, this.insertOps, this.updateOps, this.deleteOps);
      }
   }
}
