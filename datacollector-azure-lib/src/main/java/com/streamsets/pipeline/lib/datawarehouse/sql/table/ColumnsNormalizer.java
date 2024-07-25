package com.streamsets.pipeline.lib.datawarehouse.sql.table;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.conf.datawarehouse.DataConfigs;
import com.streamsets.pipeline.stage.conf.datawarehouse.TableConfig;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ColumnsNormalizer {
   private final DataConfigs dataConfigs;
   private final TableConfig tableConfigs;

   public static Builder builder() {
      return new Builder();
   }

   ColumnsNormalizer(DataConfigs dataConfigs, TableConfig tableConfigs) {
      this.dataConfigs = dataConfigs;
      this.tableConfigs = tableConfigs;
   }

   public List normalize(List records) {
      Iterator var2 = records.iterator();

      while(var2.hasNext()) {
         Record record = (Record)var2.next();
         this.normalize(record);
      }

      return records;
   }

   private Record normalize(Record record) {
      Map recordColumns = record.get().getValueAsMap();
      Set ignoreFields = this.dataConfigs.getIgnoreFields(this.tableConfigs.isCaseInsensitive());
      record.set(Field.create(new HashMap()));
      Map normalizedColumns = record.get().getValueAsMap();
      recordColumns.keySet().stream().forEach((field) -> {
         String normalizedField = this.tableConfigs.isCaseInsensitive() ? field.toUpperCase() : field;
         if (!ignoreFields.contains(normalizedField)) {
            normalizedColumns.put(normalizedField, (Field)recordColumns.get(field));
         }

      });
      return record;
   }

   public static class Builder {
      private DataConfigs dataConfigs;
      private TableConfig tableConfigs;

      public Builder setDataConfigs(DataConfigs dataConfigs) {
         this.dataConfigs = dataConfigs;
         return this;
      }

      public Builder setTableConfigs(TableConfig tableConfigs) {
         this.tableConfigs = tableConfigs;
         return this;
      }

      public ColumnsNormalizer build() {
         Preconditions.checkState(this.dataConfigs != null, "dataConfigs cannot be NULL");
         Preconditions.checkState(this.tableConfigs != null, "tableConfigs cannot be NULL");
         return new ColumnsNormalizer(this.dataConfigs, this.tableConfigs);
      }
   }
}
