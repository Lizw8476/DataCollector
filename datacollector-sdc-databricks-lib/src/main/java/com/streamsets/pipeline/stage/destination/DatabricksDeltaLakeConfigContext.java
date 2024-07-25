package com.streamsets.pipeline.stage.destination;

import com.google.common.base.Preconditions;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.utils.DataSourceOperator;

public class DatabricksDeltaLakeConfigContext {
   private final DataSourceOperator dataSourceOperator;
   private final TableDefStore tableDefStore;

   public static Builder builder() {
      return new Builder();
   }

   public DatabricksDeltaLakeConfigContext(DataSourceOperator dataSource, TableDefStore tableDefStore) {
      this.dataSourceOperator = dataSource;
      this.tableDefStore = tableDefStore;
   }

   public DataSourceOperator getDataSourceOperator() {
      return this.dataSourceOperator;
   }

   public TableDefStore getTableDefStore() {
      return this.tableDefStore;
   }

   public static class Builder {
      private DataSourceOperator dataSourceOperator;
      private TableDefStore tableDefStore;

      public Builder setDataSourceOperator(DataSourceOperator dataSourceOperator) {
         this.dataSourceOperator = dataSourceOperator;
         return this;
      }

      public Builder setTableDefStore(TableDefStore tableDefStore) {
         this.tableDefStore = tableDefStore;
         return this;
      }

      public DatabricksDeltaLakeConfigContext build() {
         Preconditions.checkState(this.dataSourceOperator != null, "dataSourceOperator cannot be NULL");
         Preconditions.checkState(this.tableDefStore != null, "tableDefStore cannot be NULL");
         return new DatabricksDeltaLakeConfigContext(this.dataSourceOperator, this.tableDefStore);
      }
   }
}
