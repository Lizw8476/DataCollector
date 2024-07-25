package com.streamsets.pipeline.stage.destination.utils;

import com.google.common.collect.Sets;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.DatabricksErrors;
import com.streamsets.pipeline.stage.destination.definitions.ColumnDefImpl;
import com.streamsets.pipeline.stage.destination.definitions.DatabricksColumnType;
import com.streamsets.stage.config.definitions.ColumnType;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.utils.DriftGenerator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DatabricksDeltaLakeDriftGenerator implements DriftGenerator {
   private final ErrorRecordHandler errorRecordHandler;

   public DatabricksDeltaLakeDriftGenerator(ErrorRecordHandler errorRecordHandler) {
      this.errorRecordHandler = errorRecordHandler;
   }

   public List generateDriftColumns(Target.Context context, TargetDataConfigs dataConfigs, Set currentColumns, Record record) {
      Map rawRecordColumns = record.get().getValueAsMap();
      Map recordColumns = new LinkedHashMap();
      Iterator var7 = rawRecordColumns.entrySet().iterator();

      while(var7.hasNext()) {
         Map.Entry entry = (Map.Entry)var7.next();
         recordColumns.put(((String)entry.getKey()).toLowerCase(), (Field)entry.getValue());
      }

      List newColumnDefs = Collections.emptyList();
      LinkedHashSet recordColumnNames = new LinkedHashSet(recordColumns.keySet());
      Set newColumns = Sets.difference(recordColumnNames, currentColumns);
      newColumns = Sets.difference(newColumns, dataConfigs.getIgnoreFields());
      if (!newColumns.isEmpty()) {
         newColumnDefs = new ArrayList();
         Iterator var10 = newColumns.iterator();

         while(var10.hasNext()) {
            String newColumn = (String)var10.next();
            Field field = (Field)recordColumns.get(newColumn);
            ColumnType columnType = dataConfigs.isAlwaysCreateVarcharColumns() ? DatabricksColumnType.STRING : DatabricksTypeHandler.getInstance().getInferredDbType(field.getType());
            if (columnType != null) {
               ((List)newColumnDefs).add((new ColumnDefImpl()).setName(newColumn).setType(columnType));
            } else if (!dataConfigs.isIgnoreFieldsWithInvalidTypes()) {
               this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(DatabricksErrors.DELTA_LAKE_22, new Object[]{"/" + newColumn, field.getType()}));
            }
         }
      }

      return (List)newColumnDefs;
   }
}
