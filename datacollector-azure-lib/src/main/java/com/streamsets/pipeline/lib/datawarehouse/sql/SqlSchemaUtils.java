package com.streamsets.pipeline.lib.datawarehouse.sql;

import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ext.DataCollectorServices;
import com.streamsets.pipeline.api.ext.json.JsonMapper;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.ColumnDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.type.ColumnType;
import com.streamsets.pipeline.stage.origin.jdbc.CommonDatabaseHeader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class SqlSchemaUtils {
   private static final JsonMapper MAPPER = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapper");
   public static final List quotedLiteralTypes;

   public static String getEntityName(String name, boolean upperCaseSchema) {
      return upperCaseSchema ? name.toUpperCase() : name;
   }

   public static String getQuotedEntityName(String name, boolean upperCaseSchema) {
      return "[" + getEntityName(name, upperCaseSchema) + "]";
   }

   public static String getQuotedEntityName(String name) {
      return "[" + name + "]";
   }

   public static String getTableReference(String schema, String table, boolean upperCaseSchema) {
      return String.format("%s.%s", getQuotedEntityName(schema, upperCaseSchema), getQuotedEntityName(table, upperCaseSchema));
   }

   public static String getLiteralValue(String value, ColumnType columnType) {
      String literalValue = value;
      if (quotedLiteralTypes.contains(columnType)) {
         literalValue = "'" + value + "'";
      }

      return literalValue;
   }

   public static List getPrimaryKeyColumns(Record record) {
      if (record.getHeader() != null && record.getHeader().getAttribute(CommonDatabaseHeader.PRIMARY_KEY_SPECIFICATION.get()) != null) {
         String primaryKeyJson = record.getHeader().getAttribute(CommonDatabaseHeader.PRIMARY_KEY_SPECIFICATION.get());

         try {
            List cdcKeyColumns = new ArrayList(((Map)MAPPER.readValue(primaryKeyJson, Map.class)).keySet());
            return cdcKeyColumns;
         } catch (IOException var4) {
            throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_55, new Object[]{primaryKeyJson});
         }
      } else {
         throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_55, new Object[]{"null"});
      }
   }

   public static String getPkOldValue(Record record, String keyPart) {
      return record.getHeader().getAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_OLD_VALUE.get(keyPart));
   }

   public static String getPkNewValue(Record record, String keyPart) {
      return record.getHeader().getAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_NEW_VALUE.get(keyPart));
   }

   public static String getColumnsDefinitionDdl(List columnDefs, Set primaryKeys) {
      StringBuilder columnsDefinitionDdl = new StringBuilder();
      columnsDefinitionDdl.append((String)columnDefs.stream().map(ColumnDef::getColumnForQuery).collect(Collectors.joining(", ")));
      if (primaryKeys != null && !primaryKeys.isEmpty()) {
         columnsDefinitionDdl.append(",\n PRIMARY KEY NONCLUSTERED (");
         columnsDefinitionDdl.append(String.join(", ", primaryKeys));
         columnsDefinitionDdl.append(") NOT ENFORCED");
      }

      return columnsDefinitionDdl.toString();
   }

   static {
      quotedLiteralTypes = ImmutableList.of(ColumnType.CHAR, ColumnType.DATE, ColumnType.DATETIME, ColumnType.DATETIME2, ColumnType.DATETIMEOFFSET, ColumnType.NCHAR, ColumnType.NVARCHAR, ColumnType.SMALLDATETIME, ColumnType.TIME, ColumnType.VARCHAR, ColumnType.XML);
   }
}
