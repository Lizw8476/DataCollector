package com.streamsets.stage.config.triggers;

import com.google.common.base.Preconditions;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.utils.SqlSchemaUtils;

public abstract class SqlIngestGenerator {
   public String getTableName(TableDef tableDef) {
      Preconditions.checkState(tableDef != null, "tableDef not set");
      return SqlSchemaUtils.getQuotedEntityName(tableDef.getName(), tableDef.isCaseSensitive());
   }

   public String getEntityName(String name, boolean upperCaseSchema) {
      return SqlSchemaUtils.getQuotedEntityName(name, upperCaseSchema);
   }

   protected abstract String createSqlTemplate(TableDef var1);

   public String generate(TableDef tableDef, String fileName, boolean indented) {
      Preconditions.checkNotNull(tableDef, "tableDef cannot be NULL");
      Preconditions.checkNotNull(fileName, "fileName cannot be NULL");
      String sql = String.format(this.createSqlTemplate(tableDef), fileName);
      if (!indented) {
         sql = sql.replaceAll("  *", " ").replace("\n", "");
      }

      return sql;
   }

   public String generate(TableDef tableDef, String fileName) {
      return this.generate(tableDef, fileName, true);
   }
}
