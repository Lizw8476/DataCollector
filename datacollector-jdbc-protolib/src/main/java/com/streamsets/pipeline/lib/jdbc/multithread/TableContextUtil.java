package com.streamsets.pipeline.lib.jdbc.multithread;

import com.google.common.base.Joiner;
import com.google.common.base.Strings;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.SQLServerErrors;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.jdbc.multithread.util.MSQueryUtil;
import com.streamsets.pipeline.lib.jdbc.multithread.util.OffsetQueryUtil;
import com.streamsets.pipeline.stage.origin.jdbc.DatabaseTable;
import com.streamsets.pipeline.stage.origin.jdbc.PrimaryKeyMetaData;
import com.streamsets.pipeline.stage.origin.jdbc.PrimaryKeyWarehouse;
import com.streamsets.pipeline.stage.origin.jdbc.CT.sqlserver.CTTableConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.CT.sqlserver.Groups;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver.CDCTableConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver.RecordFormat;
import com.streamsets.pipeline.stage.origin.jdbc.table.PartitioningMode;
import com.streamsets.pipeline.stage.origin.jdbc.table.QuoteChar;
import com.streamsets.pipeline.stage.origin.jdbc.table.TableConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.table.TableJdbcELEvalContext;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.JDBCType;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TableContextUtil {
   private static final Logger LOG = LoggerFactory.getLogger(TableContext.class);
   private static final String TABLE_METADATA_TABLE_CATALOG_CONSTANT = "TABLE_CAT";
   private static final String TABLE_METADATA_TABLE_SCHEMA_CONSTANT = "TABLE_SCHEM";
   private static final String TABLE_METADATA_TABLE_NAME_CONSTANT = "TABLE_NAME";
   private static final String COLUMN_METADATA_COLUMN_NAME = "COLUMN_NAME";
   private static final String COLUMN_METADATA_COLUMN_TYPE = "DATA_TYPE";
   private static final Joiner COMMA_JOINER = Joiner.on(",");
   public static final String GENERIC_PARTITION_SIZE_GT_ZERO_MSG = "partition size must be greater than zero";
   public static final String SQL_SERVER_CDC_TABLE_NAME_SUFFIX = "_CT";
   public static final int TYPE_ORACLE_BINARY_FLOAT = 100;
   public static final int TYPE_ORACLE_BINARY_DOUBLE = 101;
   public static final int TYPE_ORACLE_TIMESTAMP_WITH_TIME_ZONE = -101;
   public static final int TYPE_ORACLE_TIMESTAMP_WITH_LOCAL_TIME_ZONE = -102;
   public static final int TYPE_SQL_SERVER_DATETIMEOFFSET = -155;
   public static final String OFFSET_VALUE_NANO_SEPARATOR = "<n>";
   public static final String TIMESTAMP_NANOS_PATTERN = "^[0-9]+<n>[0-9]+$";
   public static final int UNLIMITED_AMOUNT_OF_TABLES = -1;
   public static final Set PARTITIONABLE_TYPES = ImmutableSet.builder().add(-6).add(5).add(4).add(-5).add(91).add(92).add(93).add(6).add(7).add(8).add(3).add(2).build();
   public static final Map VENDOR_PARTITIONABLE_TYPES;
   protected JdbcUtil jdbcUtil;

   public TableContextUtil() {
      this(UtilsProvider.getJdbcUtil());
   }

   public TableContextUtil(JdbcUtil jdbcUtil) {
      this.jdbcUtil = jdbcUtil;
   }

   public JdbcUtil getJdbcUtil() {
      return this.jdbcUtil;
   }

   protected Map getColumnNameType(Connection connection, String schema, String tableName) {
      Map columnNameToType = new LinkedHashMap();

      String column;
      try {
         ResultSet rs = this.jdbcUtil.getColumnMetadata(connection, schema, tableName);

         try {
            while(rs.next()) {
               column = rs.getString("COLUMN_NAME");
               int type = rs.getInt("DATA_TYPE");
               columnNameToType.put(column, type);
            }
         } catch (Throwable var9) {
            if (rs != null) {
               try {
                  rs.close();
               } catch (Throwable var8) {
                  var9.addSuppressed(var8);
               }
            }

            throw var9;
         }

         if (rs != null) {
            rs.close();
         }

         return columnNameToType;
      } catch (SQLException var10) {
         column = ErrorInformationRetriever.retrieveErrorCause(var10);
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_09, var10, new Object[]{tableName, column}));
         throw new StageException(JdbcErrors.JDBC_09, new Object[]{tableName, column});
      }
   }

   public static String nameForType(DatabaseVendor vendor, int jdbcType) {
      JDBCType[] var2 = (JDBCType[])JDBCType.class.getEnumConstants();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         JDBCType sqlType = var2[var4];
         if (jdbcType == sqlType.getVendorTypeNumber()) {
            return sqlType.name();
         }
      }

      switch (vendor) {
         case ORACLE:
            switch (jdbcType) {
               case -102:
                  return "TIMESTAMP WITH LOCAL TIME ZONE";
               case -101:
                  return "TIMESTAMP WITH TIME ZONE";
               default:
                  return "Unknown";
            }
         case SQL_SERVER:
            switch (jdbcType) {
               case -155:
                  return "SQLSERVER DATETIMEOFFSET";
            }
      }

      return "Unknown";
   }

   private void checkForUnsupportedOffsetColumns(LinkedHashMap offsetColumnToType) {
      List unsupportedOffsetColumnAndType = new ArrayList();
      Iterator var3 = offsetColumnToType.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry offsetColumnToTypeEntry = (Map.Entry)var3.next();
         if (OffsetQueryUtil.UNSUPPORTED_OFFSET_SQL_TYPES.contains(offsetColumnToTypeEntry.getValue())) {
            unsupportedOffsetColumnAndType.add((String)offsetColumnToTypeEntry.getKey() + " - " + offsetColumnToTypeEntry.getValue());
         }
      }

      if (!unsupportedOffsetColumnAndType.isEmpty()) {
         String errorInformation = COMMA_JOINER.join(unsupportedOffsetColumnAndType);
         LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_69, new Object[]{errorInformation}));
         throw new StageException(JdbcErrors.JDBC_69, new Object[]{errorInformation});
      }
   }

   public static String getQualifiedTableName(String schema, String tableName) {
      return StringUtils.isEmpty(schema) ? tableName : schema + "." + tableName;
   }

   public static String getQuotedQualifiedTableName(String schema, String tableName, String quoteCharacter) {
      String quoteCharacterRight = quoteCharacter.equals("[") ? "]" : quoteCharacter;
      String quotedTableName = getQuotedObjectName(tableName, quoteCharacter, quoteCharacterRight);
      return StringUtils.isEmpty(schema) ? quotedTableName : getQuotedObjectName(schema, quoteCharacter, quoteCharacterRight) + "." + quotedTableName;
   }

   public static String getQuotedObjectName(String objectName, String qLeft, String qRight) {
      return String.format("%s%s%s", qLeft, objectName, qRight);
   }

   private TableContext createTableContext(DatabaseVendor vendor, PushSource.Context context, List issues, Connection connection, String schemaName, String tableName, TableConfigBean tableConfigBean, TableJdbcELEvalContext tableJdbcELEvalContext, QuoteChar quoteChar, PrimaryKeyWarehouse primaryKeyWarehouse) throws SQLException, StageException {
      LinkedHashMap offsetColumnToType = new LinkedHashMap();
      String schemaNameOrVoid = schemaName != null ? schemaName : "";
      String qualifiedTableName = getQualifiedTableName(schemaNameOrVoid, tableName);
      Map columnNameToType = this.getColumnNameType(connection, schemaNameOrVoid, tableName);
      Map offsetColumnToStartOffset = new HashMap();
      Map offsetColumnToEndOffset = new HashMap();
      DatabaseTable databaseTable = new DatabaseTable(schemaNameOrVoid, tableName, quoteChar.getQuoteCharacter());
      PrimaryKeyMetaData primaryKeyMetaData = primaryKeyWarehouse.getPrimaryKeyMetaData(databaseTable);
      if (tableConfigBean.isOverrideDefaultOffsetColumns()) {
         if (tableConfigBean.getOffsetColumns().isEmpty()) {
            LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_21, new Object[]{tableName}));
            issues.add(context.createConfigIssue(Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_21, new Object[]{tableName}));
            return null;
         }

         Iterator var19 = tableConfigBean.getOffsetColumns().iterator();

         while(var19.hasNext()) {
            String overridenPartitionColumn = (String)var19.next();
            if (!columnNameToType.containsKey(overridenPartitionColumn)) {
               LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_22, new Object[]{tableName}));
               issues.add(context.createConfigIssue(Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_22, new Object[]{tableName, overridenPartitionColumn}));
               return null;
            }

            offsetColumnToType.put(overridenPartitionColumn, (Integer)columnNameToType.get(overridenPartitionColumn));
         }
      } else {
         List primaryKeys = new ArrayList(primaryKeyMetaData.getPrimaryKeyDescription().keySet());
         if (primaryKeys.isEmpty() && !tableConfigBean.isEnableNonIncremental()) {
            LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_21, new Object[]{tableName}));
            issues.add(context.createConfigIssue(Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_21, new Object[]{tableName}));
            return null;
         }

         primaryKeys.forEach((primaryKey) -> {
            offsetColumnToType.put(primaryKey, (Integer)columnNameToType.get(primaryKey));
         });
      }

      this.checkForUnsupportedOffsetColumns(offsetColumnToType);
      Map offsetColumnMinValues = new HashMap();
      Map offsetColumnMaxValues = new HashMap();
      if (tableConfigBean.getPartitioningMode() != PartitioningMode.DISABLED) {
         JdbcUtil var10001 = this.jdbcUtil;
         offsetColumnMinValues.putAll(JdbcUtil.getMinimumOffsetValues(vendor, connection, schemaName, tableName, quoteChar, offsetColumnToType.keySet()));
         var10001 = this.jdbcUtil;
         offsetColumnMaxValues.putAll(JdbcUtil.getMaximumOffsetValues(vendor, connection, schemaName, tableName, quoteChar, offsetColumnToType.keySet()));
      }

      if (!tableConfigBean.getOffsetColumnToInitialOffsetValue().isEmpty()) {
         if (!this.checkInitialOrLastOffsetExistsForAllPartitionColumns(tableConfigBean.getOffsetColumnToInitialOffsetValue(), offsetColumnToType, issues, context)) {
            return null;
         }

         this.populateInitialOffsetfromConfig(context, issues, tableConfigBean.getOffsetColumnToInitialOffsetValue(), tableJdbcELEvalContext, offsetColumnToStartOffset);
         this.checkForInvalidInitialOrLastOffsetValues(context, issues, qualifiedTableName, offsetColumnToType, offsetColumnToStartOffset);
      }

      if (!tableConfigBean.getOffsetColumnToLastOffsetValue().isEmpty()) {
         if (!this.checkInitialOrLastOffsetExistsForAllPartitionColumns(tableConfigBean.getOffsetColumnToLastOffsetValue(), offsetColumnToType, issues, context)) {
            return null;
         }

         if (!this.populateLastOffsetfromConfig(context, issues, tableConfigBean.getOffsetColumnToLastOffsetValue(), tableJdbcELEvalContext, offsetColumnToEndOffset)) {
            return null;
         }

         this.checkForInvalidInitialOrLastOffsetValues(context, issues, qualifiedTableName, offsetColumnToType, offsetColumnToEndOffset);
      }

      if (this.checkForInvalidOffsetsIfBothOffsetExists(tableConfigBean.getOffsetColumnToInitialOffsetValue(), tableConfigBean.getOffsetColumnToLastOffsetValue(), issues, context, columnNameToType)) {
         return null;
      } else {
         Map offsetAdjustments = new HashMap();
         offsetColumnToType.keySet().forEach((c) -> {
            offsetAdjustments.put(c, tableConfigBean.getPartitionSize());
         });
         String vendorName = this.jdbcUtil.getDatabaseVendor(connection);
         TableContext tableContext = new TableContext(vendor, vendorName, quoteChar, schemaName, tableName, offsetColumnToType, offsetColumnToStartOffset, offsetAdjustments, offsetColumnMinValues, offsetColumnMaxValues, tableConfigBean.isEnableNonIncremental(), tableConfigBean.getPartitioningMode(), tableConfigBean.getMaxNumActivePartitions(), tableConfigBean.getExtraOffsetColumnConditions(), null, primaryKeyMetaData, columnNameToType, offsetColumnToEndOffset);
         List outputReasons = new ArrayList();
         if (!TableContext.isPartitionable(tableContext, outputReasons) && !tableContext.getOffsetColumnToEndOffset().isEmpty()) {
            issues.add(context.createConfigIssue(Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_40, new Object[]{Joiner.on(", ").join(outputReasons)}));
            return null;
         } else {
            return tableContext;
         }
      }
   }

   private boolean checkForInvalidOffsetsIfBothOffsetExists(Map<String, String> offsetColumnToInitialOffsetValue, Map offsetColumnToLastOffsetValue, List issues, PushSource.Context context, Map columnNameToType) {
      if (0 != offsetColumnToInitialOffsetValue.size() && 0 != offsetColumnToLastOffsetValue.size()) {
         Map<String, ImmutablePair<String, String>> invalidOffsetValueColumns = new HashMap();
         offsetColumnToInitialOffsetValue.forEach((col, offset) -> {
            if (offsetColumnToLastOffsetValue.containsKey(col) && JdbcUtil.checkIfFirstOffsetExceedsSecond(offset, (String)offsetColumnToLastOffsetValue.get(col), (Integer)columnNameToType.get(col))) {
               invalidOffsetValueColumns.put(col, new ImmutablePair(offset, (String)offsetColumnToLastOffsetValue.get(col)));
            }

         });
         if (!invalidOffsetValueColumns.isEmpty()) {
            List errorMessages = new ArrayList();
            invalidOffsetValueColumns.forEach((key, value) -> {
               String error = "(Column : " + key.toString() + ", Initial Offset : " + ((String)value.getLeft()).toString() + ", Last Offset : " + ((String)value.getRight()).toString() + ")";
               errorMessages.add(error);
            });
            issues.add(context.createConfigIssue(Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_43, new Object[]{COMMA_JOINER.join(errorMessages)}));
         }

         return !invalidOffsetValueColumns.isEmpty();
      } else {
         return false;
      }
   }

   private boolean checkInitialOrLastOffsetExistsForAllPartitionColumns(Map offsetColumnValues, LinkedHashMap offsetColumnToType, List issues, PushSource.Context context) {
      if (!offsetColumnValues.isEmpty()) {
         Set missingColumns = Sets.difference(offsetColumnToType.keySet(), offsetColumnValues.keySet());
         Set extraColumns = Sets.difference(offsetColumnValues.keySet(), offsetColumnToType.keySet());
         if (!missingColumns.isEmpty() || !extraColumns.isEmpty()) {
            String missingCols = missingColumns.isEmpty() ? "(none)" : COMMA_JOINER.join(missingColumns);
            String extraCols = extraColumns.isEmpty() ? "(none)" : COMMA_JOINER.join(extraColumns);
            LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_23, new Object[]{missingCols, extraCols}));
            issues.add(context.createConfigIssue(Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_23, new Object[]{missingCols, extraCols}));
            return false;
         }
      }

      return true;
   }

   private void populateInitialOffsetfromConfig(PushSource.Context context, List issues, Map configuredColumnToInitialOffset, TableJdbcELEvalContext tableJdbcELEvalContext, Map offsetColumnToStartOffset) {
      Map.Entry partitionColumnInitialOffsetEntry;
      String value;
      for(Iterator var6 = configuredColumnToInitialOffset.entrySet().iterator(); var6.hasNext(); offsetColumnToStartOffset.put((String)partitionColumnInitialOffsetEntry.getKey(), value)) {
         partitionColumnInitialOffsetEntry = (Map.Entry)var6.next();

         try {
            value = tableJdbcELEvalContext.evaluateAsString("offsetColumnToInitialOffsetValue", (String)partitionColumnInitialOffsetEntry.getValue());
            if (value == null) {
               issues.add(context.createConfigIssue(Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_26, new Object[]{partitionColumnInitialOffsetEntry.getValue(), Utils.format("Expression returned date as null. Check Expression", new Object[0])}));
               return;
            }
         } catch (ELEvalException var10) {
            issues.add(context.createConfigIssue(Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_26, new Object[]{partitionColumnInitialOffsetEntry.getValue(), var10}));
            return;
         }
      }

   }

   private boolean populateLastOffsetfromConfig(PushSource.Context context, List issues, Map configuredColumnToLastOffset, TableJdbcELEvalContext tableJdbcELEvalContext, Map offsetColumnToEndOffset) {
      Map.Entry partitionColumnLastOffsetEntry;
      String value;
      for(Iterator var6 = configuredColumnToLastOffset.entrySet().iterator(); var6.hasNext(); offsetColumnToEndOffset.put((String)partitionColumnLastOffsetEntry.getKey(), value)) {
         partitionColumnLastOffsetEntry = (Map.Entry)var6.next();

         try {
            value = tableJdbcELEvalContext.evaluateAsString("offsetColumnToInitialOffsetValue", (String)partitionColumnLastOffsetEntry.getValue());
            if (value == null) {
               issues.add(context.createConfigIssue(Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_26, new Object[]{partitionColumnLastOffsetEntry.getValue(), Utils.format("Expression returned date as null. Check Expression", new Object[0])}));
               return false;
            }
         } catch (ELEvalException var10) {
            issues.add(context.createConfigIssue(Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_26, new Object[]{partitionColumnLastOffsetEntry.getValue(), var10}));
            return false;
         }
      }

      return true;
   }

   void checkForInvalidInitialOrLastOffsetValues(PushSource.Context context, List issues, String qualifiedTableName, LinkedHashMap<String, Integer> offsetColumnToType, Map offset) {
      List invalidOffsetFieldAndValue = new ArrayList();
      offsetColumnToType.forEach((offsetColumn, offsetSqlType) -> {
         String offsetValue = (String)offset.get(offsetColumn);

         try {
            if (this.jdbcUtil.isSqlTypeOneOf(offsetSqlType, 91, 92, 93)) {
               if (this.jdbcUtil.isSqlTypeOneOf(offsetSqlType, 93)) {
                  if (!isTimestampWithNanosFormat(offsetValue)) {
                     Long.valueOf(offsetValue);
                  }
               } else {
                  Long.valueOf(offsetValue);
               }
            } else {
               Field.create((Field.Type)OffsetQueryUtil.SQL_TYPE_TO_FIELD_TYPE.get(offsetSqlType), offsetValue).getValue();
            }
         } catch (IllegalArgumentException var8) {
            LOG.error(Utils.format("Invalid Offset Value {} for column {} in table {}", new Object[]{offsetValue, offsetColumn, qualifiedTableName}), var8);
            invalidOffsetFieldAndValue.add(offsetColumn + " - " + offsetValue);
         }

      });
      if (!invalidOffsetFieldAndValue.isEmpty()) {
         String invalidOffsets = COMMA_JOINER.join(invalidOffsetFieldAndValue);
         LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_25, new Object[]{qualifiedTableName, invalidOffsets}));
         throw new StageException(JdbcInitErrors.JDBC_INIT_25, new Object[]{qualifiedTableName, invalidOffsets});
      }
   }

   public Map listTablesForConfig(DatabaseVendor vendor, PushSource.Context context, List issues, Connection connection, TableConfigBean tableConfigBean, TableJdbcELEvalContext tableJdbcELEvalContext, QuoteChar quoteChar, PrimaryKeyWarehouse primaryKeyWarehouse, int maxNumberOfTables) {
      Map tableContextMap = new LinkedHashMap();

      Pattern tableExclusion;
      try {
         tableExclusion = StringUtils.isEmpty(tableConfigBean.getTableExclusionPattern()) ? null : Pattern.compile(tableConfigBean.getTableExclusionPattern());
      } catch (IllegalArgumentException var23) {
         throw new StageException(JdbcInitErrors.JDBC_INIT_51, new Object[]{tableConfigBean.getTableExclusionPattern(), var23.getMessage()});
      }

      Pattern schemaExclusion;
      try {
         schemaExclusion = StringUtils.isEmpty(tableConfigBean.getSchemaExclusionPattern()) ? null : Pattern.compile(tableConfigBean.getSchemaExclusionPattern());
      } catch (IllegalArgumentException var22) {
         throw new StageException(JdbcInitErrors.JDBC_INIT_51, new Object[]{tableConfigBean.getSchemaExclusionPattern(), var22.getMessage()});
      }

      List tablePatternList = tableConfigBean.isTablePatternListProvided() ? tableConfigBean.getTablePatternList() : Collections.singletonList(tableConfigBean.getTablePattern());
      int numberOfTables = 0;
      Iterator var15 = tablePatternList.iterator();

      while(var15.hasNext()) {
         String tablePattern = (String)var15.next();

         String schemaName;
         try {
            ResultSet rs = this.jdbcUtil.getTableAndViewMetadata(connection, tableConfigBean.getSchema(), tablePattern);

            try {
               while(rs.next()) {
                  schemaName = rs.getString("TABLE_SCHEM");
                  String tableName = rs.getString("TABLE_NAME");
                  if ((tableExclusion == null || !tableExclusion.matcher(tableName).matches()) && (schemaExclusion == null || !schemaExclusion.matcher(schemaName).matches())) {
                     TableContext tableContext = this.createTableContext(vendor, context, issues, connection, schemaName, tableName, tableConfigBean, tableJdbcELEvalContext, quoteChar, primaryKeyWarehouse);
                     if (tableContext != null) {
                        tableContextMap.put(getQualifiedTableName(schemaName, tableName), tableContext);
                        ++numberOfTables;
                     }
                  }
               }
            } catch (Throwable var24) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var21) {
                     var24.addSuppressed(var21);
                  }
               }

               throw var24;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (SQLException var25) {
            schemaName = ErrorInformationRetriever.retrieveErrorCause(var25);
            LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_210, var25, new Object[]{tablePattern, schemaName}));
            throw new StageException(JdbcErrors.JDBC_210, new Object[]{tablePattern, schemaName});
         }
      }

      if (maxNumberOfTables != -1 && numberOfTables > maxNumberOfTables) {
         LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_205, new Object[]{numberOfTables, maxNumberOfTables}));
         throw new StageException(JdbcErrors.JDBC_205, new Object[]{numberOfTables, maxNumberOfTables});
      } else {
         return tableContextMap;
      }
   }

   public static String getPartitionSizeValidationError(DatabaseVendor vendor, int colType, String column, String partitionSize) {
      switch (colType) {
         case -6:
         case 4:
         case 5:
            try {
               int intVal = Integer.parseInt(partitionSize);
               if (intVal <= 0) {
                  return createPartitionSizeValidationError(vendor, column, partitionSize, colType, "partition size must be greater than zero");
               }
               break;
            } catch (NumberFormatException var10) {
               return createPartitionSizeValidationError(vendor, column, partitionSize, colType, var10.getMessage());
            }
         case -5:
         case 91:
         case 92:
         case 93:
            try {
               long longVal = Long.parseLong(partitionSize);
               if (longVal <= 0L) {
                  return createPartitionSizeValidationError(vendor, column, partitionSize, colType, "partition size must be greater than zero");
               }
               break;
            } catch (NumberFormatException var9) {
               return createPartitionSizeValidationError(vendor, column, partitionSize, colType, var9.getMessage());
            }
         case 2:
         case 3:
            try {
               BigDecimal decimalValue = new BigDecimal(partitionSize);
               if (decimalValue.signum() < 1) {
                  return createPartitionSizeValidationError(vendor, column, partitionSize, colType, "partition size must be greater than zero");
               }
               break;
            } catch (NumberFormatException var6) {
               return createPartitionSizeValidationError(vendor, column, partitionSize, colType, var6.getMessage());
            }
         case 6:
         case 7:
            try {
               float floatVal = Float.parseFloat(partitionSize);
               if (floatVal <= 0.0F) {
                  return createPartitionSizeValidationError(vendor, column, partitionSize, colType, "partition size must be greater than zero");
               }
               break;
            } catch (NumberFormatException var8) {
               return createPartitionSizeValidationError(vendor, column, partitionSize, colType, var8.getMessage());
            }
         case 8:
            try {
               double doubleVal = Double.parseDouble(partitionSize);
               if (doubleVal <= 0.0) {
                  return createPartitionSizeValidationError(vendor, column, partitionSize, colType, "partition size must be greater than zero");
               }
            } catch (NumberFormatException var7) {
               return createPartitionSizeValidationError(vendor, column, partitionSize, colType, var7.getMessage());
            }
      }

      return null;
   }

   private static String createPartitionSizeValidationError(DatabaseVendor vendor, String colName, String partitionSize, int sqlType, String errorMsg) {
      return String.format("Partition size of %s is invalid for offset column %s (type %s): %s", partitionSize, colName, nameForType(vendor, sqlType), errorMsg);
   }

   public static boolean allOffsetsBeyondMaxValues(TableContext tableContext, Map currentColumnOffsets) {
      return allOffsetsBeyondMaxValues(tableContext.getVendor(), tableContext.getOffsetColumnToType(), currentColumnOffsets, tableContext.getOffsetColumnToMaxValues());
   }

   public static boolean allOffsetsBeyondMaxValues(DatabaseVendor databaseVendor, Map offsetColumnToJdbcType, Map currentColumnOffsets, Map maxColumnOffsets) {
      if (maxColumnOffsets == null) {
         LOG.trace("maxColumnOffsets is null; returning false from allOffsetsBeyondMaxValues");
         return false;
      } else {
         Iterator var4 = maxColumnOffsets.entrySet().iterator();

         String col;
         String max;
         int offsetJdbcType;
         String current;
         do {
            if (!var4.hasNext()) {
               return true;
            }

            Map.Entry entry = (Map.Entry)var4.next();
            col = (String)entry.getKey();
            max = (String)entry.getValue();
            offsetJdbcType = (Integer)offsetColumnToJdbcType.get(col);
            current = (String)currentColumnOffsets.get(col);
         } while(current != null && compareOffsetValues(offsetJdbcType, databaseVendor, current, max) > 0);

         LOG.trace("Current offset {} is less than max offset {} for column {}; returning false from allOffsetsBeyondMaxValues", new Object[]{current, max, col});
         return false;
      }
   }

   public static int compareOffsetValues(TableContext tableContext, String column, String leftOffsetValue, String rightOffsetValue) {
      return compareOffsetValues((Integer)tableContext.getOffsetColumnToType().get(column), tableContext.getVendor(), leftOffsetValue, rightOffsetValue);
   }

   public static int compareOffsetValues(int offsetJdbcType, DatabaseVendor databaseVendor, String leftOffset, String rightOffset) {
      if (databaseVendor != null) {
         ZonedDateTime left;
         ZonedDateTime right;
         switch (databaseVendor) {
            case ORACLE:
               if (((Set)VENDOR_PARTITIONABLE_TYPES.get(DatabaseVendor.ORACLE)).contains(offsetJdbcType)) {
                  switch (offsetJdbcType) {
                     case -102:
                     case -101:
                        left = ZonedDateTime.parse(leftOffset, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                        right = ZonedDateTime.parse(rightOffset, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                        return left.compareTo(right);
                     default:
                        throw new IllegalStateException(Utils.format("Unsupported type: {} for vendor {}", new Object[]{offsetJdbcType, databaseVendor.name()}));
                  }
               }
               break;
            case SQL_SERVER:
               if (((Set)VENDOR_PARTITIONABLE_TYPES.get(DatabaseVendor.SQL_SERVER)).contains(offsetJdbcType) && offsetJdbcType == -155) {
                  left = ZonedDateTime.parse(leftOffset, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                  right = ZonedDateTime.parse(rightOffset, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                  return left.compareTo(right);
               }
         }
      }

      switch (offsetJdbcType) {
         case -6:
         case 4:
         case 5:
            int leftInt = Integer.parseInt(leftOffset);
            int rightInt = Integer.parseInt(rightOffset);
            return Integer.compare(leftInt, rightInt);
         case -5:
         case 91:
         case 92:
            long leftLong = Long.parseLong(leftOffset);
            long rightLong = Long.parseLong(rightOffset);
            return Long.compare(leftLong, rightLong);
         case 2:
         case 3:
            BigDecimal leftDecimal = new BigDecimal(leftOffset);
            BigDecimal rightDecimal = new BigDecimal(rightOffset);
            return leftDecimal.compareTo(rightDecimal);
         case 6:
         case 7:
            float leftFloat = Float.parseFloat(leftOffset);
            float rightFloat = Float.parseFloat(rightOffset);
            return Float.compare(leftFloat, rightFloat);
         case 8:
            double leftDouble = Double.parseDouble(leftOffset);
            double rightDouble = Double.parseDouble(rightOffset);
            return Double.compare(leftDouble, rightDouble);
         case 93:
            Timestamp leftTs = getTimestampForOffsetValue(leftOffset);
            Timestamp rightTs = getTimestampForOffsetValue(rightOffset);
            return leftTs.compareTo(rightTs);
         default:
            throw new IllegalStateException(Utils.format("Unsupported type: {}", new Object[]{offsetJdbcType}));
      }
   }

   public static void updateOffsetMapwithMinMax(TableContext tableContext, Map<String, String> inputMap, Map compareMap, OffsetComparisonType comparisonType) {
      inputMap.replaceAll((columnName, inputValue) -> {
         String comparedValue = (String)compareMap.get(columnName);
         int greaterOrNot = compareOffsetValues(tableContext, columnName, inputValue, comparedValue);
         if (comparisonType == OffsetComparisonType.MAXIMUM) {
            return greaterOrNot <= 0 ? comparedValue : inputValue;
         } else {
            return greaterOrNot <= 0 ? inputValue : comparedValue;
         }
      });
   }

   public static String generateNextPartitionOffset(TableContext tableContext, String column, String offset) {
      String partitionSize = (String)tableContext.getOffsetColumnToPartitionOffsetAdjustments().get(column);
      int offsetColumnType = (Integer)tableContext.getOffsetColumnToType().get(column);
      switch (tableContext.getVendor()) {
         case ORACLE:
            if (((Set)VENDOR_PARTITIONABLE_TYPES.get(DatabaseVendor.ORACLE)).contains(offsetColumnType)) {
               switch (offsetColumnType) {
                  case -102:
                  case -101:
                     return ZonedDateTime.parse(offset, DateTimeFormatter.ISO_OFFSET_DATE_TIME).plusSeconds((long)Integer.parseInt(partitionSize)).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                  default:
                     throw new IllegalStateException(Utils.format("Unsupported type: {}", new Object[]{offsetColumnType}));
               }
            }
            break;
         case SQL_SERVER:
            if (((Set)VENDOR_PARTITIONABLE_TYPES.get(DatabaseVendor.SQL_SERVER)).contains(offsetColumnType) && offsetColumnType == -155) {
               return ZonedDateTime.parse(offset, DateTimeFormatter.ISO_OFFSET_DATE_TIME).plusSeconds((long)Integer.parseInt(partitionSize)).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            }
      }

      switch (offsetColumnType) {
         case -6:
         case 4:
         case 5:
            int int1 = Integer.parseInt(offset);
            int int2 = Integer.parseInt(partitionSize);
            return String.valueOf(int1 + int2);
         case -5:
         case 91:
         case 92:
            long long1 = Long.parseLong(offset);
            long long2 = Long.parseLong(partitionSize);
            return String.valueOf(long1 + long2);
         case 2:
         case 3:
            BigDecimal decimal1 = new BigDecimal(offset);
            BigDecimal decimal2 = new BigDecimal(partitionSize);
            return decimal1.add(decimal2).toString();
         case 6:
         case 7:
            float float1 = Float.parseFloat(offset);
            float float2 = Float.parseFloat(partitionSize);
            return String.valueOf(float1 + float2);
         case 8:
            double double1 = Double.parseDouble(offset);
            double double2 = Double.parseDouble(partitionSize);
            return String.valueOf(double1 + double2);
         case 93:
            Timestamp timestamp1 = getTimestampForOffsetValue(offset);
            long timestampAdj = Long.parseLong(partitionSize);
            Timestamp timestamp2 = Timestamp.from(timestamp1.toInstant().plusMillis(timestampAdj));
            return getOffsetValueForTimestamp(timestamp2);
         default:
            return null;
      }
   }

   public static String getOffsetValueForTimestamp(Timestamp timestamp) {
      return getOffsetValueForTimestampParts(timestamp.getTime(), timestamp.getNanos());
   }

   public static String getOffsetValueForTimestampParts(long millis, int nanos) {
      int nanosAdjusted = nanos % 1000000;
      String nanosStr = nanosAdjusted > 0 ? String.valueOf(nanosAdjusted) : "";
      return String.format("%d%s%s", millis, "<n>", nanosStr);
   }

   public static boolean isTimestampWithNanosFormat(String offsetValue) {
      Pattern timestampNanosStrPattern = Pattern.compile("^[0-9]+<n>[0-9]+$");
      return timestampNanosStrPattern.matcher(offsetValue).matches();
   }

   public static Timestamp getTimestampForOffsetValue(String offsetValue) {
      String[] parts = StringUtils.splitByWholeSeparator(offsetValue, "<n>");
      Utils.checkState(parts.length <= 2, String.format("offsetValue of %s invalid; should contain at most one occurence of nanos separator %s", offsetValue, "<n>"));
      long millis = Long.parseLong(parts[0]);
      Timestamp timestamp = new Timestamp(millis);
      if (parts.length == 2) {
         String nanosStr = parts[1];
         if (StringUtils.isNotBlank(nanosStr) && StringUtils.isNumeric(nanosStr)) {
            int nanos = Integer.parseInt(nanosStr) % 1000000;
            long nanosFromMillis = millis % 1000L;
            timestamp.setNanos((int)nanosFromMillis * 1000000 + nanos);
         }
      }

      return timestamp;
   }

   public Map listCTTablesForConfig(Connection connection, CTTableConfigBean tableConfigBean, PrimaryKeyWarehouse primaryKeyWarehouse) {
      Map tableContextMap = new LinkedHashMap();

      Pattern exclusionPattern;
      try {
         exclusionPattern = StringUtils.isEmpty(tableConfigBean.tableExclusionPattern) ? null : Pattern.compile(tableConfigBean.tableExclusionPattern);
      } catch (IllegalArgumentException var14) {
         throw new StageException(JdbcInitErrors.JDBC_INIT_51, new Object[]{tableConfigBean.tableExclusionPattern, var14.getMessage()});
      }

      long currentVersion = this.getCurrentVersion(connection);

      String schemaName;
      try {
         ResultSet rs = this.jdbcUtil.getTableMetadata(connection, tableConfigBean.schema, tableConfigBean.tablePattern);

         try {
            while(rs.next()) {
               schemaName = rs.getString("TABLE_SCHEM");
               String tableName = rs.getString("TABLE_NAME");
               if (exclusionPattern == null || !exclusionPattern.matcher(tableName).matches()) {
                  try {
                     if (this.validateTable(connection, schemaName, tableName) <= currentVersion) {
                        tableContextMap.put(getQualifiedTableName(schemaName, tableName), this.createCTTableContext(connection, schemaName, tableName, tableConfigBean, currentVersion, primaryKeyWarehouse));
                     } else {
                        LOG.debug(ErrorLogFormatter.formatError(SQLServerErrors.SQL_SERVER_INIT_02, new Object[]{schemaName + "." + tableName}));
                     }
                  } catch (StageException | SQLException var13) {
                     LOG.debug(ErrorLogFormatter.formatError(SQLServerErrors.SQL_SERVER_INIT_02, new Object[]{schemaName + "." + tableName}));
                  }
               }
            }
         } catch (Throwable var15) {
            if (rs != null) {
               try {
                  rs.close();
               } catch (Throwable var12) {
                  var15.addSuppressed(var12);
               }
            }

            throw var15;
         }

         if (rs != null) {
            rs.close();
         }

         return tableContextMap;
      } catch (SQLException var16) {
         schemaName = ErrorInformationRetriever.retrieveErrorCause(var16);
         ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var16);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var16, new Object[]{schemaName}));
         throw new StageException(errorCode, new Object[]{schemaName, var16});
      }
   }

   public Map listCDCTablesForConfig(Connection connection, CDCTableConfigBean tableConfigBean, boolean enableSchemaChanges, RecordFormat recordFormat) {
      Map tableContextMap = new LinkedHashMap();

      Pattern exclusionPattern;
      try {
         exclusionPattern = StringUtils.isEmpty(tableConfigBean.tableExclusionPattern) ? null : Pattern.compile(tableConfigBean.tableExclusionPattern);
      } catch (IllegalArgumentException var16) {
         throw new StageException(JdbcInitErrors.JDBC_INIT_51, new Object[]{tableConfigBean.tableExclusionPattern, var16.getMessage()});
      }

      String tablePattern = tableConfigBean.capture_instance + "_CT";
      String cdcSchema = "cdc";

      String schemaName;
      try {
         ResultSet rs = this.jdbcUtil.getTableMetadata(connection, "cdc", tablePattern);

         try {
            while(rs.next()) {
               schemaName = rs.getString("TABLE_SCHEM");
               String tableName = rs.getString("TABLE_NAME");
               if (exclusionPattern == null || !exclusionPattern.matcher(tableName).matches()) {
                  Map columnNameToType = null;
                  if (enableSchemaChanges) {
                     columnNameToType = this.getColumnNameType(connection, schemaName, tableName);
                     columnNameToType.remove("__$start_lsn");
                     columnNameToType.remove("__$end_lsn");
                     columnNameToType.remove("__$seqval");
                     columnNameToType.remove("__$operation");
                     columnNameToType.remove("__$update_mask");
                     columnNameToType.remove("__$command_id");
                  }

                  try {
                     tableContextMap.put(getQualifiedTableName(schemaName, tableName), this.createCDCTableContext(schemaName, tableName, tableConfigBean.initialOffset, columnNameToType, recordFormat));
                  } catch (StageException | SQLException var15) {
                     LOG.error(ErrorLogFormatter.formatError(SQLServerErrors.SQL_SERVER_INIT_02, new Object[]{schemaName + "." + tableName, var15}));
                  }
               }
            }
         } catch (Throwable var17) {
            if (rs != null) {
               try {
                  rs.close();
               } catch (Throwable var14) {
                  var17.addSuppressed(var14);
               }
            }

            throw var17;
         }

         if (rs != null) {
            rs.close();
         }

         return tableContextMap;
      } catch (SQLException var18) {
         schemaName = ErrorInformationRetriever.retrieveErrorCause(var18);
         ErrorCode errorCode = GenericSQLErrorCodeRetriever.getInstance().getErrorCodeFromException(var18);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var18, new Object[]{schemaName}));
         throw new StageException(errorCode, new Object[]{schemaName, var18});
      }
   }

   private long getCurrentVersion(Connection connection) {
      try {
         PreparedStatement preparedStatement = connection.prepareStatement(MSQueryUtil.getCurrentVersion());

         long var4;
         try {
            ResultSet resultSet = preparedStatement.executeQuery();

            try {
               if (!resultSet.next()) {
                  throw new StageException(SQLServerErrors.SQL_SERVER_INIT_05, new Object[0]);
               }

               var4 = resultSet.getLong(1);
            } catch (Throwable var8) {
               if (resultSet != null) {
                  try {
                     resultSet.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (resultSet != null) {
               resultSet.close();
            }
         } catch (Throwable var9) {
            if (preparedStatement != null) {
               try {
                  preparedStatement.close();
               } catch (Throwable var6) {
                  var9.addSuppressed(var6);
               }
            }

            throw var9;
         }

         if (preparedStatement != null) {
            preparedStatement.close();
         }

         return var4;
      } catch (SQLException var10) {
         String errorInfo = ErrorInformationRetriever.retrieveErrorCause(var10);
         LOG.error(ErrorLogFormatter.formatException(SQLServerErrors.SQL_SERVER_INIT_04, var10, new Object[]{errorInfo}));
         throw new StageException(SQLServerErrors.SQL_SERVER_INIT_04, new Object[]{errorInfo});
      }
   }

   private long validateTable(Connection connection, String schema, String table) {
      String query = MSQueryUtil.getMinVersion(schema, table);

      try {
         PreparedStatement validation = connection.prepareStatement(query);

         long var7;
         try {
            ResultSet resultSet = validation.executeQuery();

            try {
               if (!resultSet.next()) {
                  LOG.error(ErrorLogFormatter.formatError(SQLServerErrors.SQL_SERVER_INIT_02, new Object[]{table}));
                  throw new StageException(SQLServerErrors.SQL_SERVER_INIT_02, new Object[]{table});
               }

               var7 = resultSet.getLong("min_valid_version");
            } catch (Throwable var11) {
               if (resultSet != null) {
                  try {
                     resultSet.close();
                  } catch (Throwable var10) {
                     var11.addSuppressed(var10);
                  }
               }

               throw var11;
            }

            if (resultSet != null) {
               resultSet.close();
            }
         } catch (Throwable var12) {
            if (validation != null) {
               try {
                  validation.close();
               } catch (Throwable var9) {
                  var12.addSuppressed(var9);
               }
            }

            throw var12;
         }

         if (validation != null) {
            validation.close();
         }

         return var7;
      } catch (SQLException var13) {
         String errorInfo = ErrorInformationRetriever.retrieveErrorCause(var13);
         LOG.error(ErrorLogFormatter.formatException(SQLServerErrors.SQL_SERVER_INIT_03, var13, new Object[]{table, errorInfo}));
         throw new StageException(SQLServerErrors.SQL_SERVER_INIT_03, new Object[]{table, errorInfo});
      }
   }

   private TableContext createCTTableContext(Connection connection, String schemaName, String tableName, CTTableConfigBean tableConfigBean, long currentSyncVersion, PrimaryKeyWarehouse primaryKeyWarehouse) throws SQLException, StageException {
      LinkedHashMap offsetColumnToType = new LinkedHashMap();
      Map columnNameToType = this.getColumnNameType(connection, schemaName, tableName);
      Map offsetColumnToStartOffset = new HashMap();
      DatabaseTable databaseTable = new DatabaseTable(schemaName, tableName, "[");
      PrimaryKeyMetaData primaryKeyMetaData = primaryKeyWarehouse.getPrimaryKeyMetaData(databaseTable);
      List primaryKeys = this.jdbcUtil.getPrimaryKeys(connection, schemaName, tableName);
      if (primaryKeys.isEmpty()) {
         LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_21, new Object[]{tableName}));
         throw new StageException(JdbcInitErrors.JDBC_INIT_21, new Object[]{tableName});
      } else {
         primaryKeys.forEach((primaryKey) -> {
            offsetColumnToType.put(primaryKey, (Integer)columnNameToType.get(primaryKey));
         });
         offsetColumnToType.put("SYS_CHANGE_VERSION", -5);
         long initalSyncVersion = tableConfigBean.initialOffset;
         if (tableConfigBean.initialOffset < 0L) {
            initalSyncVersion = currentSyncVersion;
         }

         Map offsetAdjustments = new HashMap();
         Map offsetColumnMinValues = new HashMap();
         Map offsetColumnMaxValues = new HashMap();
         PartitioningMode partitioningMode = TableConfigBean.PARTITIONING_MODE_DEFAULT_VALUE;
         return new TableContext(DatabaseVendor.SQL_SERVER, QuoteChar.NONE, schemaName, tableName, offsetColumnToType, offsetColumnToStartOffset, offsetAdjustments, offsetColumnMinValues, offsetColumnMaxValues, true, partitioningMode, 0, "", initalSyncVersion, primaryKeys, primaryKeyMetaData);
      }
   }

   private TableContext createCDCTableContext(String schemaName, String tableName, String initalOffset, Map columnToType, RecordFormat recordFormat) throws SQLException, StageException {
      LinkedHashMap offsetColumnToType = new LinkedHashMap();
      Map offsetColumnToStartOffset = new HashMap();
      if (!Strings.isNullOrEmpty(initalOffset)) {
         offsetColumnToStartOffset.put("__$start_lsn", initalOffset);
      }

      offsetColumnToType.put("__$start_lsn", -3);
      offsetColumnToType.put("__$seqval", -3);
      offsetColumnToType.put("__$sdc.txn_window", 4);
      Map offsetAdjustments = new HashMap();
      Map offsetColumnMinValues = new HashMap();
      Map offsetColumnMaxValues = new HashMap();
      PartitioningMode partitioningMode = TableConfigBean.PARTITIONING_MODE_DEFAULT_VALUE;
      CDCTableContext tableContext = new CDCTableContext(DatabaseVendor.SQL_SERVER, QuoteChar.NONE, schemaName, tableName, offsetColumnToType, offsetColumnToStartOffset, offsetAdjustments, offsetColumnMinValues, offsetColumnMaxValues, true, partitioningMode, 0, "", recordFormat);
      if (columnToType != null) {
         tableContext.setColumnToType(columnToType);
      }

      return tableContext;
   }

   static {
      VENDOR_PARTITIONABLE_TYPES = ImmutableMap.builder().put(DatabaseVendor.ORACLE, ImmutableSet.of(-101, -102)).put(DatabaseVendor.SQL_SERVER, ImmutableSet.of(-155)).build();
   }
}
