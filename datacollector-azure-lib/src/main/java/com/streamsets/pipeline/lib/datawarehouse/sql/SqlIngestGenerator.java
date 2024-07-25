package com.streamsets.pipeline.lib.datawarehouse.sql;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.TableDef;

public abstract class SqlIngestGenerator {
   protected abstract String createSqlTemplate(TableDef var1, String var2) throws StageException;

   public String generate(TableDef tableDef, String stagedFile) throws StageException {
      Preconditions.checkNotNull(tableDef, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "tableDef");
      Preconditions.checkNotNull(stagedFile, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "stagedFile");
      return this.createSqlTemplate(tableDef, stagedFile);
   }
}
