package com.streamsets.pipeline.stage.conf.datawarehouse;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.store.TableDefStore;
import com.zaxxer.hikari.HikariDataSource;

public class AzureDataWarehouseConfigContext {
   private HikariDataSource dataSource;
   private TableDefStore tableDefStore;

   public static Builder builder() {
      return new Builder();
   }

   public AzureDataWarehouseConfigContext(HikariDataSource dataSource, TableDefStore tableDefStore) {
      this.dataSource = dataSource;
      this.tableDefStore = tableDefStore;
   }

   public HikariDataSource getDataSource() {
      return this.dataSource;
   }

   public TableDefStore getTableDefStore() {
      return this.tableDefStore;
   }

   public static class Builder {
      private HikariDataSource dataSource;
      private TableDefStore tableDefStore;

      public Builder setDataSource(HikariDataSource dataSource) {
         this.dataSource = dataSource;
         return this;
      }

      public Builder setTableDefStore(TableDefStore tableDefStore) {
         this.tableDefStore = tableDefStore;
         return this;
      }

      public AzureDataWarehouseConfigContext build() {
         Preconditions.checkState(this.dataSource != null, "dataSource cannot be NULL");
         Preconditions.checkState(this.tableDefStore != null, "tableDefStore cannot be NULL");
         return new AzureDataWarehouseConfigContext(this.dataSource, this.tableDefStore);
      }
   }
}
