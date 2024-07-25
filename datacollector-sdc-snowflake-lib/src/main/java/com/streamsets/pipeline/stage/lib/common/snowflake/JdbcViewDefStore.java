package com.streamsets.pipeline.stage.lib.common.snowflake;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.lib.common.snowflake.utils.SqlUtils;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.utils.DataSourceOperator;
import com.streamsets.stage.config.utils.DriftDetector;

public class JdbcViewDefStore extends JdbcBaseDefStore {
   public static Builder builder() {
      return new Builder();
   }

   public JdbcViewDefStore(DataSourceOperator dataSourceOperator, String database, String schema, boolean upperCaseSchema) {
      super(dataSourceOperator, database, schema, false, upperCaseSchema);
   }

   protected String getDescDdl(String database, String schema, String table) {
      return SqlUtils.getDescViewDdl(database, schema, table, this.upperCaseSchema);
   }

   public boolean upperCaseSchema() {
      return this.upperCaseSchema;
   }

   public TableDef queryDriftChanges(TableDef tableDef, DriftDetector.DriftResult result) throws StageException {
      throw new UnsupportedOperationException();
   }

   public static class Builder {
      private DataSourceOperator dataSourceOperator;
      private String database;
      private String schema;
      private boolean upperCaseSchema;

      public Builder setDataSourceOperator(DataSourceOperator dataSourceOperator) {
         this.dataSourceOperator = dataSourceOperator;
         return this;
      }

      public Builder setDatabase(String database) {
         this.database = database;
         return this;
      }

      public Builder setSchema(String schema) {
         this.schema = schema;
         return this;
      }

      public Builder setUpperCaseSchema(boolean upperCaseSchema) {
         this.upperCaseSchema = upperCaseSchema;
         return this;
      }

      public JdbcViewDefStore build() {
         Preconditions.checkState(this.dataSourceOperator != null, "dataSourceOperator cannot be NULL");
         Preconditions.checkState(this.database != null, "database cannot be NULL");
         Preconditions.checkState(this.schema != null, "schema cannot be NULL");
         return new JdbcViewDefStore(this.dataSourceOperator, this.database, this.schema, this.upperCaseSchema);
      }
   }
}
