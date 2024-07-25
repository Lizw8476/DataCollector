package com.streamsets.pipeline.lib.datawarehouse.record;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.conf.datawarehouse.DataConfigs;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public class RecordFilter {
   private final Target.Context context;
   private final DataConfigs dataConfigs;
   private final ErrorRecordHandler errorRecordHandler;

   public static Builder builder() {
      return new Builder();
   }

   RecordFilter(Target.Context context, DataConfigs dataConfigs, ErrorRecordHandler errorRecordHandler) {
      this.context = context;
      this.dataConfigs = dataConfigs;
      this.errorRecordHandler = errorRecordHandler;
   }

   public List filter(Iterator records) {
      List list = new ArrayList();

      while(records.hasNext()) {
         Record record = (Record)records.next();
         if (record != null) {
            Field recordColumnsRoot = record.get(this.dataConfigs.getRowFieldPath());
            if (recordColumnsRoot == null) {
               this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_01, new Object[]{this.dataConfigs.getRowFieldPath()}));
               record = null;
            }

            if (record != null) {
               if (!recordColumnsRoot.getType().isOneOf(new Field.Type[]{Type.MAP, Type.LIST_MAP})) {
                  this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_02, new Object[]{this.dataConfigs.getRowFieldPath()}));
               } else {
                  record.set(recordColumnsRoot);
                  record.set(recordColumnsRoot);
                  list.add(record);
               }
            }
         }
      }

      return list;
   }

   public static class Builder {
      private Target.Context context;
      private DataConfigs dataConfigs;
      private ErrorRecordHandler errorRecordHandler;

      public Builder setContext(Target.Context context) {
         this.context = context;
         return this;
      }

      public Builder setDataConfigs(DataConfigs dataConfigs) {
         this.dataConfigs = dataConfigs;
         return this;
      }

      public Builder setErrorRecordHandler(ErrorRecordHandler errorRecordHandler) {
         this.errorRecordHandler = errorRecordHandler;
         return this;
      }

      public RecordFilter build() {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(this.dataConfigs != null, "dataConfigs cannot be NULL");
         Preconditions.checkState(this.errorRecordHandler != null, "errorRecordHandler cannot be NULL");
         return new RecordFilter(this.context, this.dataConfigs, this.errorRecordHandler);
      }
   }
}
