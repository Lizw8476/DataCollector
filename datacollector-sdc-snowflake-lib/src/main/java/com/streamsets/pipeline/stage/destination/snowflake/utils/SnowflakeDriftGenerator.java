package com.streamsets.pipeline.stage.destination.snowflake.utils;

import com.google.common.collect.Sets;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.destination.snowflake.definitions.ColumnDefImpl;
import com.streamsets.pipeline.stage.destination.snowflake.definitions.SnowflakeColumnType;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.utils.DriftGenerator;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeDriftGenerator implements DriftGenerator {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeDriftGenerator.class);
   private static final String DECIMAL_WITH_SCALE_AND_PRECISION = "DECIMAL(%s,%s)";

   public List generateDriftColumns(Target.Context context, TargetDataConfigs dataConfigs, Set currentColumns, Record record) {
      Map recordColumns = record.get().getValueAsMap();
      List newColumnDefs = Collections.emptyList();
      LinkedHashSet recordColumnNames = new LinkedHashSet(recordColumns.keySet());
      Set newColumns = Sets.difference(recordColumnNames, currentColumns);
      newColumns = Sets.difference(newColumns, dataConfigs.getIgnoreFields());
      if (!newColumns.isEmpty()) {
         newColumnDefs = new ArrayList();
         Iterator var9 = newColumns.iterator();

         while(true) {
            while(var9.hasNext()) {
               String newColumn = (String)var9.next();
               Field field = (Field)recordColumns.get(newColumn);
               if (!dataConfigs.isAlwaysCreateVarcharColumns() && dataConfigs.replicateDecimalValues() && field.getType().equals(Type.DECIMAL)) {
                  String typeAsString = String.format("DECIMAL(%s,%s)", SqlSchemaUtils.getPrecision(field), SqlSchemaUtils.getScale(field));
                  ((List)newColumnDefs).add((new ColumnDefImpl()).setName(newColumn).setType(SnowflakeColumnType.DECIMAL).setTypeAsString(typeAsString));
               } else {
                  SnowflakeColumnType newColumnType = dataConfigs.isAlwaysCreateVarcharColumns() ? SnowflakeColumnType.VARCHAR : SnowflakeTypeHandler.getInstance().getInferredDbType(field.getType());
                  if (newColumnType != null) {
                     ((List)newColumnDefs).add((new ColumnDefImpl()).setName(newColumn).setType(newColumnType));
                  } else if (!dataConfigs.isIgnoreFieldsWithInvalidTypes()) {
                     String newColumnPath = "/" + newColumn;
                     LOG.error(ErrorLogFormatter.formatError(Errors.SNOWFLAKE_03, new Object[]{newColumnPath, field.getType()}));
                     context.toError(record, Errors.SNOWFLAKE_03, new Object[]{newColumnPath, field.getType()});
                  }
               }
            }

            return (List)newColumnDefs;
         }
      } else {
         return (List)newColumnDefs;
      }
   }
}
