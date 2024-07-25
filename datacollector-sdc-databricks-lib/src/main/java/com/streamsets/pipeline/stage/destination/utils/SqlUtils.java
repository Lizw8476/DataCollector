package com.streamsets.pipeline.stage.destination.utils;

import com.streamsets.pipeline.stage.destination.definitions.ColumnDefImpl;
import com.streamsets.pipeline.stage.destination.definitions.DatabricksColumnType;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;

public class SqlUtils {
   private SqlUtils() {
   }

   public static String getCreateTemporaryTableSql(String temporaryTableName, TableDef tableDef, String location) {
      String createTableQuery = String.format("CREATE TABLE %s (%s) USING DELTA", temporaryTableName, getTemporaryTableColumnMappings(tableDef));
      if (StringUtils.isNotBlank(location)) {
         createTableQuery = createTableQuery.concat(String.format(" LOCATION '%s%s'", location, temporaryTableName));
      }

      return createTableQuery;
   }

   private static String getTemporaryTableColumnMappings(TableDef tableDef) {
      Map columnMapping = new HashMap();
      columnMapping.put("_CDC_OP_", "STRING");
      tableDef.getColumns().forEach((column) -> {
         columnMapping.put(column.getName(), column.getType().toString());
      });
      return (String)columnMapping.entrySet().stream().map((column) -> {
         return ((String)column.getKey()).concat(" ").concat((String)column.getValue());
      }).collect(Collectors.joining(", "));
   }

   public static String getCopyIntoQuery(TargetDataConfigs dataConfigs, String tableName, TableDef tableDef, String stageUrl, String stagedFile) {
      return String.format("COPY INTO %s FROM (%s) FILEFORMAT = %s %s COPY_OPTIONS ('force' = 'true')", tableName, getSelectFromStage(tableDef, dataConfigs, stageUrl, stagedFile), dataConfigs.getFileFormat(), getFormatOptions(dataConfigs));
   }

   private static String getSelectFromStage(TableDef tableDef, TargetDataConfigs dataConfigs, String stageUrl, String stagedFile) {
      return String.format("SELECT %s FROM \"%s/%s\"", getColumnMapping(tableDef, dataConfigs), stageUrl, stagedFile);
   }

   private static String getColumnMapping(TableDef tableDef, TargetDataConfigs dataConfigs) {
      String columnMapping = " * ";
      if (dataConfigs.getFileFormat().equals(FileFormat.CSV)) {
         String columnSchema = "CAST(_c%d AS %s) AS `%s`";
         String delimiter = ", ";
         List columns = new ArrayList();
         if (dataConfigs.isCdcData()) {
            columns.add(new ColumnDefImpl("_CDC_OP_", DatabricksColumnType.STRING));
         }

         columns.addAll(tableDef.getColumns());
         columnMapping = (String)columns.stream().map((column) -> {
            return String.format(columnSchema, columns.indexOf(column), column.getTypeAsString(), column.getName());
         }).collect(Collectors.joining(delimiter));
      }

      return columnMapping;
   }

   private static String getFormatOptions(TargetDataConfigs dataConfigs) {
      return dataConfigs.getFileFormat().equals(FileFormat.CSV) ? String.format("FORMAT_OPTIONS ('header' = 'false','quote' = '\\%s','delimiter' = '\\%s','escape' = '\\%s','nullValue' = '%s' )", dataConfigs.getCsvFileFormatConfig().getQuoteChar(), dataConfigs.getCsvFileFormatConfig().getColumnSeparator(), dataConfigs.getCsvFileFormatConfig().getEscapeChar(), getFormatNullValue(dataConfigs.getStringSerializableFileFormatConfig().getNullValue())) : "";
   }

   private static String getFormatNullValue(String nullValue) {
      return String.format(nullValue.equals("\\N") ? String.format("\\%s", nullValue) : String.format("%s", nullValue));
   }
}
