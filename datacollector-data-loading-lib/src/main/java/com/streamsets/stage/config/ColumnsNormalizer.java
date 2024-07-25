package com.streamsets.stage.config;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ColumnsNormalizer {
   private static final Logger LOG = LoggerFactory.getLogger(ColumnsNormalizer.class);
   private final TargetDataConfigs dataConfigs;

   public static Builder builder() {
      return new Builder();
   }

   ColumnsNormalizer(TargetDataConfigs dataConfigs) {
      this.dataConfigs = dataConfigs;
   }

   public void normalize(List records) {
      Iterator var2 = records.iterator();

      while(var2.hasNext()) {
         Record record = (Record)var2.next();
         this.normalize(record);
      }

   }

   void normalize(Record record) {
      Map recordColumns = record.get().getValueAsMap();
      record.set(Field.create(new HashMap()));
      Field rowField = record.get();
      Map normalizedColumns = rowField.getValueAsMap();
      Iterator var5 = recordColumns.entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry entry = (Map.Entry)var5.next();
         String columnName = (String)entry.getKey();
         if (!this.dataConfigs.getIgnoreFields().contains(columnName)) {
            if (this.dataConfigs.isUpperCaseSchema()) {
               columnName = columnName.toUpperCase();
            }

            normalizedColumns.put(columnName, (Field)entry.getValue());
         }
      }

   }

   public void normalizeJdbcHeaderMetadata(List records, String table) {
      if (this.dataConfigs.isPKMetadataFromJdbcHeader()) {
         Iterator var3 = records.iterator();

         while(var3.hasNext()) {
            Record record = (Record)var3.next();

            try {
               this.dataConfigs.addPrimaryKeyColumns(table, SqlSchemaUtils.getPrimaryKeyColumns(record));
            } catch (StageException var6) {
               LOG.trace("Primary Key information not available in header for record of table: {}", table);
            }
         }
      }

   }

   public static class Builder {
      private TargetDataConfigs dataConfigs;

      public Builder setDataConfigs(TargetDataConfigs dataConfigs) {
         this.dataConfigs = dataConfigs;
         return this;
      }

      public ColumnsNormalizer build() {
         Preconditions.checkState(this.dataConfigs != null, "dataConfigs cannot be NULL");
         return new ColumnsNormalizer(this.dataConfigs);
      }
   }
}
