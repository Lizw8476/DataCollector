package com.streamsets.pipeline.stage.bigquery.enterprise.destination;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils.BigQueryApiHelper;
import com.streamsets.stage.config.definitions.TableDefStore;

public class BigQueryConfigContext {
   private final TableDefStore tableDefStore;
   private final BigQueryApiHelper bigQueryApiHelper;

   public static Builder builder() {
      return new Builder();
   }

   public BigQueryConfigContext(TableDefStore tableDefStore, BigQueryApiHelper bigQueryApiHelper) {
      this.tableDefStore = tableDefStore;
      this.bigQueryApiHelper = bigQueryApiHelper;
   }

   public TableDefStore getTableDefStore() {
      return this.tableDefStore;
   }

   public BigQueryApiHelper getBigQueryApiHelper() {
      return this.bigQueryApiHelper;
   }

   public static class Builder {
      private TableDefStore tableDefStore;
      private BigQueryApiHelper bigQueryApiHelper;

      public Builder setTableDefStore(TableDefStore tableDefStore) {
         this.tableDefStore = tableDefStore;
         return this;
      }

      public Builder setBigQueryApiHelper(BigQueryApiHelper bigQueryApiHelper) {
         this.bigQueryApiHelper = bigQueryApiHelper;
         return this;
      }

      public BigQueryConfigContext build() {
         Preconditions.checkState(this.tableDefStore != null, "tableDefStore cannot be NULL");
         Preconditions.checkState(this.bigQueryApiHelper != null, "bigQueryApiHelper cannot be NULL");
         return new BigQueryConfigContext(this.tableDefStore, this.bigQueryApiHelper);
      }
   }
}
