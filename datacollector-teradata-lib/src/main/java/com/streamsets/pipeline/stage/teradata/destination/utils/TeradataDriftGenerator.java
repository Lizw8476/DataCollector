package com.streamsets.pipeline.stage.teradata.destination.utils;

import com.google.common.collect.Sets;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.teradata.destination.Errors;
import com.streamsets.pipeline.stage.teradata.destination.definitions.ColumnDefImpl;
import com.streamsets.pipeline.stage.teradata.destination.definitions.TeradataColumnType;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.utils.DriftGenerator;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class TeradataDriftGenerator implements DriftGenerator {
   private static final String SCALE_AND_PRECISION = "(%s,%s)";
   private final ErrorRecordHandler errorRecordHandler;

   public TeradataDriftGenerator(ErrorRecordHandler errorRecordHandler) {
      this.errorRecordHandler = errorRecordHandler;
   }

   public List generateDriftColumns(Target.Context context, TargetDataConfigs dataConfigs, Set currentColumns, Record record) {
      Map rawRecordColumns = record.get().getValueAsMap();
      Map recordColumns = new LinkedHashMap(rawRecordColumns);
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
            TeradataColumnType columnType = dataConfigs.isAlwaysCreateVarcharColumns() ? TeradataColumnType.CV : TeradataTypeHandler.getInstance().getInferredDbType(field.getType());
            if (columnType != null) {
               String readableType;
               if (TeradataColumnType.D.equals(columnType)) {
                  String decimalFormat = String.format("(%s,%s)", SqlSchemaUtils.getPrecision(field), SqlSchemaUtils.getScale(field));
                  readableType = TeradataTypeHandler.getInstance().getDdlType(columnType, decimalFormat);
               } else {
                  readableType = TeradataTypeHandler.getInstance().getDdlType(columnType);
               }

               ((List)newColumnDefs).add((new ColumnDefImpl()).setName(newColumn).setType(columnType).setTypeAsString(readableType));
            } else if (!dataConfigs.isIgnoreFieldsWithInvalidTypes()) {
               this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(Errors.TERADATA_22, new Object[]{"/" + newColumn, field.getType()}));
            }
         }
      }

      return (List)newColumnDefs;
   }
}
