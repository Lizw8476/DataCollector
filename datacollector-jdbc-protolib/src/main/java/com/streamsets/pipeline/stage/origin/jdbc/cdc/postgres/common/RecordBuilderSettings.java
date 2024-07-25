package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.stage.origin.jdbc.PrimaryKeyWarehouse;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.PostgresWalRecordTransformer;

public class RecordBuilderSettings {
   private final Source.Context context;
   private final WalRecordFilter filter;
   private final PostgresWalRecordTransformer transformer;
   private final PrimaryKeyWarehouse primaryKeyWarehouse;

   public RecordBuilderSettings(Source.Context context, WalRecordFilter filter, PostgresWalRecordTransformer transformer, PrimaryKeyWarehouse primaryKeyWarehouse) {
      this.context = context;
      this.filter = filter;
      this.transformer = transformer;
      this.primaryKeyWarehouse = primaryKeyWarehouse;
   }

   public Source.Context getContext() {
      return this.context;
   }

   public WalRecordFilter getFilter() {
      return this.filter;
   }

   public PostgresWalRecordTransformer getTransformer() {
      return this.transformer;
   }

   public PrimaryKeyWarehouse getPrimaryKeyWarehouse() {
      return this.primaryKeyWarehouse;
   }
}
