package com.streamsets.stage.config.utils;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class RecordFilter {
   private final Target.Context context;
   private final TargetDataConfigs dataConfigs;

   public static Builder builder() {
      return new Builder();
   }

   RecordFilter(Target.Context context, TargetDataConfigs dataConfigs) {
      this.context = context;
      this.dataConfigs = dataConfigs;
   }

   public List filter(Iterator records) {
      List list = new ArrayList();

      while(records.hasNext()) {
         Record record = (Record)records.next();
         if (this.dataConfigs.isCdcData()) {
            String operationType = record.getHeader().getAttribute("sdc.operation.type");
            if (operationType == null) {
               this.context.toError(record, DataLoadingErrors.DATA_LOADING_12, new Object[0]);
               record = null;
            }
         }

         if (record != null) {
            Field recordColumnsRoot = record.get(this.dataConfigs.getRowFieldPath());
            if (recordColumnsRoot == null) {
               this.context.toError(record, DataLoadingErrors.DATA_LOADING_11, new Object[]{this.dataConfigs.getRowFieldPath()});
               record = null;
            }

            if (record != null) {
               if (!recordColumnsRoot.getType().isOneOf(new Field.Type[]{Type.MAP, Type.LIST_MAP})) {
                  this.context.toError(record, DataLoadingErrors.DATA_LOADING_13, new Object[]{this.dataConfigs.getRowFieldPath()});
               } else {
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
      private TargetDataConfigs dataConfigs;

      public Builder setContext(Target.Context context) {
         this.context = context;
         return this;
      }

      public Builder setDataConfigs(TargetDataConfigs dataConfigs) {
         this.dataConfigs = dataConfigs;
         return this;
      }

      public RecordFilter build() {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(this.dataConfigs != null, "dataConfigs cannot be NULL");
         return new RecordFilter(this.context, this.dataConfigs);
      }
   }
}
