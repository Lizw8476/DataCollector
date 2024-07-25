package com.streamsets.pipeline.lib.jdbc;

import com.codahale.metrics.Timer;
import com.google.common.base.Strings;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorCodeRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationAction;
import com.streamsets.pipeline.stage.origin.jdbc.CommonDatabaseHeader;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Array;
import java.sql.Connection;
import java.sql.JDBCType;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.zip.DataFormatException;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class JdbcBaseRecordWriter implements JdbcRecordWriter {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcBaseRecordWriter.class);
   private final List customMappings;
   private final String connectionString;
   private final DatabaseVendor vendor;
   private final DataSource dataSource;
   private final String schema;
   private final String tableName;
   private final boolean rollbackOnError;
   private final boolean caseSensitive;
   private final List customDataSqlStateCodes;
   private boolean useLegacyZonedDatetimeFormatMySQL;
   private Map columnsToFields = new LinkedHashMap();
   private Map columnsToParameters = new LinkedHashMap();
   private final List generatedColumnMappings;
   private Map columnType = new HashMap();
   private List primaryKeyColumns;
   private Map columnsWithoutPrimaryKeys;
   JdbcRecordReader recordReader;
   private Set binaryTypes = new HashSet(Arrays.asList(-2, 2004, -4, -3));
   private Set textTypes = new HashSet(Arrays.asList(1, 12, 2004, -16, -15, -9, -1, 2009, 2005, 2011));
   private Set numericTypes = new HashSet(Arrays.asList(-7, -6, 5, 4, -5, 3, 2, 6, 7, 8));
   private Set dateTypes = new HashSet(Arrays.asList(91, 92, 93));
   private static final int COLUMN_NAME = 4;
   private static final int DATA_TYPE = 5;
   private static final String MSSQL = "Microsoft";
   protected final int defaultOpCode;
   protected final UnsupportedOperationAction unsupportedAction;
   private final List primaryKeyParams;
   protected final JdbcUtil jdbcUtil;
   protected final boolean isMariaDB;
   ErrorCodeRetriever errorCodeRetriever;

   public JdbcBaseRecordWriter(String connectionString, DataSource dataSource, String schema, String tableName, boolean rollbackOnError, List customMappings, int defaultOpCode, UnsupportedOperationAction unsupportedAction, JdbcRecordReader recordReader, List generatedColumnMappings, boolean caseSensitive, List customDataSqlStateCodes, ErrorCodeRetriever errorCodeRetriever) throws StageException {
      this.errorCodeRetriever = errorCodeRetriever;
      this.jdbcUtil = new JdbcUtil(this.errorCodeRetriever);
      this.connectionString = connectionString;
      this.vendor = DatabaseVendor.forUrl(connectionString);
      this.dataSource = dataSource;
      if (Strings.isNullOrEmpty(schema) && tableName.contains(".") && !caseSensitive) {
         LOG.warn("Schema in the tableName is no longer supported. Schema should defined in Schema configuration: {}", tableName);
         String[] parts = tableName.split("\\.");
         if (parts.length != 2) {
            throw new StageException(JdbcErrors.JDBC_16, new Object[]{tableName});
         }

         this.schema = parts[0];
         this.tableName = tableName;
      } else {
         this.schema = schema;
         this.tableName = tableName;
      }

      this.rollbackOnError = rollbackOnError;
      this.customMappings = customMappings;
      this.defaultOpCode = defaultOpCode;
      this.unsupportedAction = unsupportedAction;
      this.recordReader = recordReader;
      this.generatedColumnMappings = generatedColumnMappings;
      this.caseSensitive = caseSensitive;
      this.customDataSqlStateCodes = customDataSqlStateCodes;
      this.useLegacyZonedDatetimeFormatMySQL = false;
      this.createDefaultFieldMappings();
      this.createCustomFieldMappings();
      this.lookupPrimaryKeys();
      this.primaryKeyParams = new LinkedList();
      this.columnsWithoutPrimaryKeys = new HashMap(this.columnsToFields);
      Iterator var16 = this.primaryKeyColumns.iterator();

      while(var16.hasNext()) {
         String key = (String)var16.next();
         this.primaryKeyParams.add((String)this.getColumnsToParameters().get(key));
         this.columnsWithoutPrimaryKeys.remove(key);
      }

      this.isMariaDB = DatabaseVendor.forUrl(this.getConnectionString()) == DatabaseVendor.MARIADB;
   }

   public void deinit() {
   }

   void lookupPrimaryKeys() throws StageException {
      Connection connection = null;

      try {
         connection = this.dataSource.getConnection();
         this.primaryKeyColumns = this.jdbcUtil.getPrimaryKeys(connection, this.schema, this.tableName);
      } catch (SQLException var11) {
         String formattedError = ErrorInformationRetriever.retrieveErrorCause(var11);
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_17, var11, new Object[]{this.tableName, formattedError}));
         throw new StageException(JdbcErrors.JDBC_17, new Object[]{this.tableName, formattedError});
      } finally {
         if (connection != null) {
            try {
               connection.close();
            } catch (SQLException var10) {
               LOG.error(ErrorInformationRetriever.retrieveErrorCause(var10), var10);
            }
         }

      }

   }

   int getColumnType(String columnName) {
      return (Integer)this.columnType.get(columnName);
   }

   private void createDefaultFieldMappings() throws StageException {
      try {
         Connection connection = this.dataSource.getConnection();

         try {
            this.createDefaultFieldMappings(connection);
         } catch (Throwable var5) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (connection != null) {
            connection.close();
         }

      } catch (SQLException var6) {
         String errorMessage = ErrorInformationRetriever.retrieveErrorCause(var6);
         ErrorCode errorCode = this.errorCodeRetriever.getErrorCodeFromException(var6);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var6, new Object[]{errorMessage}));
         throw new StageException(errorCode, new Object[]{errorMessage});
      }
   }

   protected void createDefaultFieldMappings(Connection connection) {
      String columnName;
      try {
         ResultSet columns = this.jdbcUtil.getTableMetadata(connection, this.schema, this.tableName);

         try {
            if (!columns.next()) {
               throw new StageException(JdbcErrors.JDBC_16, new Object[]{this.getTableName()});
            }
         } catch (Throwable var8) {
            if (columns != null) {
               try {
                  columns.close();
               } catch (Throwable var6) {
                  var8.addSuppressed(var6);
               }
            }

            throw var8;
         }

         if (columns != null) {
            columns.close();
         }

         columns = this.jdbcUtil.getColumnMetadata(connection, this.schema, this.tableName);

         try {
            while(columns.next()) {
               columnName = columns.getString(4);
               this.columnsToFields.put(columnName, "/" + columnName);
               this.columnsToParameters.put(columnName, "?");
               this.columnType.put(columnName, columns.getInt(5));
            }
         } catch (Throwable var7) {
            if (columns != null) {
               try {
                  columns.close();
               } catch (Throwable var5) {
                  var7.addSuppressed(var5);
               }
            }

            throw var7;
         }

         if (columns != null) {
            columns.close();
         }

      } catch (SQLException var9) {
         columnName = ErrorInformationRetriever.retrieveErrorCause(var9);
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_09, var9, new Object[]{this.tableName, columnName}));
         throw new StageException(JdbcErrors.JDBC_09, new Object[]{this.tableName, columnName});
      }
   }

   protected void createCustomFieldMappings() {
      Iterator var1 = this.customMappings.iterator();

      while(var1.hasNext()) {
         JdbcFieldColumnParamMapping mapping = (JdbcFieldColumnParamMapping)var1.next();
         LOG.debug("Custom mapping field {} to column {}", mapping.field, mapping.columnName);
         if (this.columnsToFields.containsKey(mapping.columnName)) {
            LOG.debug("Mapping field {} to column {}", mapping.field, mapping.columnName);
            this.columnsToFields.put(mapping.columnName, mapping.field);
            this.columnsToParameters.put(mapping.columnName, mapping.paramValue);
         }
      }

   }

   static String getSQLTypeName(Field.Type type, String column) throws OnRecordErrorException {
      switch (type) {
         case BOOLEAN:
            return "BOOLEAN";
         case CHAR:
            return "CHAR";
         case BYTE:
            return "BINARY";
         case SHORT:
            return "SMALLINT";
         case INTEGER:
            return "INTEGER";
         case LONG:
            return "BIGINT";
         case FLOAT:
            return "FLOAT";
         case DOUBLE:
            return "DOUBLE";
         case DATE:
            return "DATE";
         case TIME:
            return "TIME";
         case DATETIME:
            return "TIMESTAMP";
         case DECIMAL:
            return "DECIMAL";
         case STRING:
            return "VARCHAR";
         case BYTE_ARRAY:
            return "VARBINARY";
         case LIST_MAP:
         case LIST:
            return "ARRAY";
         default:
            LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_37, new Object[]{type.name(), column}));
            throw new OnRecordErrorException(JdbcErrors.JDBC_37, new Object[]{type.name(), column});
      }
   }

   protected String getConnectionString() {
      return this.connectionString;
   }

   protected List getCustomDataSqlStateCodes() {
      return this.customDataSqlStateCodes;
   }

   protected String getTableName() {
      if (!Strings.isNullOrEmpty(this.schema)) {
         return this.caseSensitive ? "\"" + this.schema + "\".\"" + this.tableName + "\"" : this.schema + "." + this.tableName;
      } else {
         return this.caseSensitive ? "\"" + this.tableName + "\"" : this.tableName;
      }
   }

   DataSource getDataSource() {
      return this.dataSource;
   }

   Map getColumnsToFields() {
      return this.columnsToFields;
   }

   Map getColumnsToParameters() {
      return this.columnsToParameters;
   }

   List getPrimaryKeyColumns() {
      return this.primaryKeyColumns;
   }

   List getPrimaryKeyParams() {
      return this.primaryKeyParams;
   }

   Map getColumnsToFieldNoPK() {
      return this.columnsWithoutPrimaryKeys;
   }

   boolean getRollbackOnError() {
      return this.rollbackOnError;
   }

   static List unpackList(List value) {
      List unpackedList = new ArrayList();
      Iterator var2 = value.iterator();

      while(var2.hasNext()) {
         Field item = (Field)var2.next();
         unpackedList.add(item.getValue());
      }

      return unpackedList;
   }

   List getGeneratedColumnMappings() {
      return this.generatedColumnMappings;
   }

   void writeGeneratedColumns(PreparedStatement statement, Iterator iter, List errorRecords, ResultSet generatedKeysResultSet) throws SQLException {
      ResultSetMetaData md = generatedKeysResultSet.getMetaData();
      int numColumns = md.getColumnCount();

      while(true) {
         Record record;
         Field opField;
         do {
            if (!generatedKeysResultSet.next()) {
               return;
            }

            record = (Record)iter.next();
            opField = record.get("/operation");
         } while(opField != null && opField.getValueAsInteger() != 1);

         for(int i = 1; i <= numColumns; ++i) {
            String columnName = null;
            Object value = null;
            int columnType = -1;

            try {
               columnName = md.getColumnName(i);
               value = generatedKeysResultSet.getObject(i);
               columnType = md.getColumnType(i);
               Field field = this.jdbcUtil.resultToField(md, generatedKeysResultSet, i, 0, 0, UnknownTypeAction.STOP_PIPELINE);
               if (field == null) {
                  LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_03, new Object[]{columnName, columnType, value, null}));
                  errorRecords.add(new OnRecordErrorException(record, JdbcErrors.JDBC_03, new Object[]{columnName, columnType, value, null}));
               }

               record.set(((JdbcFieldColumnMapping)this.generatedColumnMappings.get(i - 1)).field, field);
            } catch (StageException | IOException var14) {
               LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_03, var14, new Object[]{columnName, columnType, value, var14}));
               errorRecords.add(new OnRecordErrorException(record, JdbcErrors.JDBC_03, new Object[]{columnName, columnType, value, var14}));
            }
         }
      }
   }

   boolean isColumnTypeNumeric(int columnType) {
      return this.numericTypes.contains(columnType);
   }

   boolean isColumnTypeText(int columnType) {
      return this.textTypes.contains(columnType);
   }

   boolean isColumnTypeDate(int columnType) {
      return this.dateTypes.contains(columnType);
   }

   boolean isColumnTypeBinary(int columnType) {
      return this.binaryTypes.contains(columnType);
   }

   int setParamsToStatement(int paramIdx, PreparedStatement statement, Map columnsToParameters, Record record, Connection connection, int opCode) throws OnRecordErrorException {
      Iterator var7 = columnsToParameters.keySet().iterator();

      while(var7.hasNext()) {
         String column = (String)var7.next();
         Field field = record.get(this.recordReader.getFieldPath(column, this.getColumnsToFields(), opCode));
         Field.Type fieldType = field.getType();
         Object value = field.getValue();
         int columnType = this.getColumnType(column);

         String columnScale;
         try {
            if (value == null) {
               statement.setObject(paramIdx, null, columnType);
               ++paramIdx;
               continue;
            }

            switch (fieldType) {
               case BOOLEAN:
                  if (columnType != 16) {
                     LOG.debug("fieldType: {} and column: {} not directly compatible. Attempting to use setObject()", fieldType, column);
                     this.setFieldValue(statement, paramIdx, field, column, columnType, record);
                  } else {
                     statement.setBoolean(paramIdx, (Boolean)value);
                  }
                  break;
               case CHAR:
               case STRING:
                  if (!this.isColumnTypeText(columnType)) {
                     LOG.debug("fieldType: {} and column: {} not directly compatible. Attempting to use setObject()", fieldType, column);
                     this.setFieldValue(statement, paramIdx, field, column, columnType, record);
                  } else {
                     statement.setString(paramIdx, String.valueOf(value));
                  }
                  break;
               case BYTE:
                  if (!this.isColumnTypeNumeric(columnType)) {
                     LOG.debug("fieldType: {} and column: {} not directly compatible. Attempting to use setObject()", fieldType, column);
                     this.setFieldValue(statement, paramIdx, field, column, columnType, record);
                  } else {
                     statement.setByte(paramIdx, (Byte)value);
                  }
                  break;
               case SHORT:
                  if (!this.isColumnTypeNumeric(columnType)) {
                     LOG.debug("fieldType: {} and column: {} not directly compatible. Attempting to use setObject()", fieldType, column);
                     this.setFieldValue(statement, paramIdx, field, column, columnType, record);
                  } else {
                     statement.setShort(paramIdx, (Short)value);
                  }
                  break;
               case INTEGER:
                  if (!this.isColumnTypeNumeric(columnType)) {
                     LOG.debug("fieldType: {} and column: {} not directly compatible. Attempting to use setObject()", fieldType, column);
                     this.setFieldValue(statement, paramIdx, field, column, columnType, record);
                  } else {
                     statement.setInt(paramIdx, (Integer)value);
                  }
                  break;
               case LONG:
                  if (!this.isColumnTypeNumeric(columnType)) {
                     LOG.debug("fieldType: {} and column: {} not directly compatible. Attempting to use setObject()", fieldType, column);
                     this.setFieldValue(statement, paramIdx, field, column, columnType, record);
                  } else {
                     statement.setLong(paramIdx, (Long)value);
                  }
                  break;
               case FLOAT:
                  if (!this.isColumnTypeNumeric(columnType)) {
                     LOG.debug("fieldType: {} and column: {} not directly compatible. Attempting to use setObject()", fieldType, column);
                     this.setFieldValue(statement, paramIdx, field, column, columnType, record);
                  } else {
                     statement.setFloat(paramIdx, (Float)value);
                  }
                  break;
               case DOUBLE:
                  if (!this.isColumnTypeNumeric(columnType)) {
                     LOG.debug("fieldType: {} and column: {} not directly compatible. Attempting to use setObject()", fieldType, column);
                     this.setFieldValue(statement, paramIdx, field, column, columnType, record);
                  } else {
                     statement.setDouble(paramIdx, (Double)value);
                  }
                  break;
               case DATE:
               case TIME:
               case DATETIME:
                  if (!this.isColumnTypeDate(columnType)) {
                     LOG.debug("fieldType: {} and column: {} not directly compatible. Attempting to use setObject()", fieldType, column);
                     this.setFieldValue(statement, paramIdx, field, column, columnType, record);
                  } else {
                     statement.setTimestamp(paramIdx, field.getValueAsDate() == null ? null : new Timestamp(field.getValueAsDatetime().getTime()));
                  }
                  break;
               case DECIMAL:
                  if (!this.isColumnTypeNumeric(columnType)) {
                     LOG.debug("fieldType: {} and column: {} not directly compatible. Attempting to use setObject()", fieldType, column);
                     this.setFieldValue(statement, paramIdx, field, column, columnType, record);
                  } else if (connection.getMetaData().getDriverName().contains("Microsoft")) {
                     LOG.debug("Since {} is being used we will send the record as object", connection.getMetaData().getDriverName());
                     columnScale = String.format("jdbc.%s.scale", column);
                     Set attributes = record.getHeader().getAttributeNames();
                     if (attributes.contains(columnScale)) {
                        String scaleValue = record.getHeader().getAttribute(columnScale);
                        value = ((BigDecimal)value).setScale(Integer.parseInt(scaleValue));
                     }

                     statement.setObject(paramIdx, value, this.getColumnType(column));
                  } else {
                     statement.setBigDecimal(paramIdx, (BigDecimal)value);
                  }
                  break;
               case BYTE_ARRAY:
                  if (!this.isColumnTypeBinary(columnType)) {
                     LOG.debug("fieldType: {} and column: {} not directly compatible. Attempting to use setObject()", fieldType, column);
                     this.setFieldValue(statement, paramIdx, field, column, columnType, record);
                  } else {
                     statement.setBytes(paramIdx, (byte[])value);
                  }
                  break;
               case LIST_MAP:
               case FILE_REF:
               case MAP:
                  throw new DataFormatException(String.format(JdbcErrors.JDBC_36.getMessage(), fieldType.name()));
               case LIST:
                  List fieldList = field.getValueAsList();
                  if (fieldList.size() > 0) {
                     Field.Type elementFieldType = ((Field)fieldList.get(0)).getType();
                     Array array = connection.createArrayOf(getSQLTypeName(elementFieldType, column), unpackList(fieldList).toArray());
                     statement.setArray(paramIdx, array);
                  } else {
                     statement.setArray(paramIdx, null);
                  }
                  break;
               case ZONED_DATETIME:
                  if (this.vendor == DatabaseVendor.POSTGRESQL || this.vendor == DatabaseVendor.AURORA_POSTGRESQL || this.vendor == DatabaseVendor.STREAMSETS_POSTGRESQL_PROXY) {
                     value = ((ZonedDateTime)value).toOffsetDateTime();
                     statement.setObject(paramIdx, value);
                     continue;
                  }
               default:
                  LOG.debug("fieldType: {} handled by default case. Attempting to use setObject()", fieldType);
                  this.setFieldValue(statement, paramIdx, field, column, columnType, record);
            }
         } catch (DataFormatException var17) {
            columnScale = JDBCType.valueOf(columnType).getName();
            LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_08, var17, new Object[]{field.getValue(), fieldType.toString(), column, columnScale, var17.getMessage()}));
            throw new OnRecordErrorException(record, JdbcErrors.JDBC_08, new Object[]{field.getValue(), fieldType.toString(), column, columnScale, var17.getMessage()});
         } catch (SQLException var18) {
            LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_23, var18, new Object[]{field.getValue(), fieldType.toString(), column, this.getColumnType(column), var18.getMessage()}));
            throw new OnRecordErrorException(record, JdbcErrors.JDBC_23, new Object[]{field.getValue(), fieldType.toString(), column, this.getColumnType(column), var18.getMessage()});
         }

         ++paramIdx;
      }

      return paramIdx;
   }

   private void setFieldValue(PreparedStatement statement, int paramIdx, Field field, String column, int columnType, Record record) {
      Object value = field.getValue();
      Field.Type fieldType = field.getType();

      try {
         if (this.vendor == DatabaseVendor.MYSQL) {
            switch (columnType) {
               case -16:
               case -15:
               case -9:
               case -1:
               case 1:
               case 12:
               case 2005:
               case 2011:
                  if (fieldType != Type.ZONED_DATETIME) {
                     statement.setObject(paramIdx, field.getValueAsString(), columnType);
                     break;
                  } else if (this.useLegacyZonedDatetimeFormatMySQL) {
                     statement.setObject(paramIdx, field.getValueAsZonedDateTime().toString(), columnType);
                     break;
                  }
               default:
                  statement.setObject(paramIdx, value, columnType);
                  break;
               case -7:
               case 16:
                  statement.setObject(paramIdx, field.getValueAsBoolean(), columnType);
                  break;
               case -6:
                  if (fieldType == Type.BOOLEAN) {
                     statement.setObject(paramIdx, Boolean.TRUE.equals(value) ? 1 : 0, columnType);
                  } else {
                     statement.setObject(paramIdx, field.getValueAsByte(), columnType);
                  }
                  break;
               case -5:
                  if (fieldType == Type.BOOLEAN) {
                     statement.setObject(paramIdx, Boolean.TRUE.equals(value) ? 1 : 0, columnType);
                  } else {
                     statement.setObject(paramIdx, field.getValueAsLong(), columnType);
                  }
                  break;
               case -4:
               case -3:
               case -2:
                  if (fieldType == Type.ZONED_DATETIME) {
                     statement.setObject(paramIdx, field.getValueAsZonedDateTime().toString(), columnType);
                  } else {
                     statement.setObject(paramIdx, field.getValueAsString(), columnType);
                  }
                  break;
               case 2:
               case 3:
                  if (fieldType == Type.BOOLEAN) {
                     statement.setObject(paramIdx, Boolean.TRUE.equals(value) ? 1.0 : 0.0, columnType);
                  } else {
                     statement.setObject(paramIdx, field.getValueAsDecimal(), columnType);
                  }
                  break;
               case 4:
                  if (fieldType == Type.BOOLEAN) {
                     statement.setObject(paramIdx, Boolean.TRUE.equals(value) ? 1 : 0, columnType);
                  } else {
                     statement.setObject(paramIdx, field.getValueAsInteger(), columnType);
                  }
                  break;
               case 5:
                  if (fieldType == Type.BOOLEAN) {
                     statement.setObject(paramIdx, Boolean.TRUE.equals(value) ? 1 : 0, columnType);
                  } else {
                     statement.setObject(paramIdx, field.getValueAsShort(), columnType);
                  }
                  break;
               case 6:
                  if (fieldType == Type.BOOLEAN) {
                     statement.setObject(paramIdx, Boolean.TRUE.equals(value) ? 1 : 0, columnType);
                  } else {
                     statement.setObject(paramIdx, field.getValueAsFloat(), columnType);
                  }
                  break;
               case 7:
               case 8:
                  if (fieldType == Type.BOOLEAN) {
                     statement.setObject(paramIdx, Boolean.TRUE.equals(value) ? 1.0 : 0.0, columnType);
                  } else {
                     statement.setObject(paramIdx, field.getValueAsDouble(), columnType);
                  }
            }
         } else {
            statement.setObject(paramIdx, value, columnType);
         }

      } catch (Exception var10) {
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_23, var10, new Object[]{field.getValue(), fieldType.toString(), column, columnType, var10.getMessage()}));
         throw new OnRecordErrorException(record, JdbcErrors.JDBC_23, new Object[]{field.getValue(), fieldType.toString(), column, columnType, var10.getMessage()});
      }
   }

   int setPrimaryKeys(int index, Record record, PreparedStatement statement, int opCode) throws OnRecordErrorException {
      for(Iterator var5 = this.getPrimaryKeyColumns().iterator(); var5.hasNext(); ++index) {
         String key = (String)var5.next();
         Field field = record.get(this.recordReader.getFieldPath(key, this.getColumnsToFields(), opCode));
         if (field == null) {
            LOG.error("Primary key {} is missing in record", key);
            throw new OnRecordErrorException(record, JdbcErrors.JDBC_19, new Object[]{key});
         }

         Object value = field.getValue();
         String oldValue = record.getHeader().getAttribute(CommonDatabaseHeader.PRIMARY_KEY_COLUMN_OLD_VALUE.get(key));
         if (oldValue != null) {
            value = oldValue;
         }

         try {
            statement.setObject(index, value, this.getColumnType(key));
         } catch (SQLException var11) {
            LOG.error("SQLException thrown: {}", var11.getMessage());
            throw new OnRecordErrorException(record, JdbcErrors.JDBC_19, new Object[]{key, var11});
         }
      }

      return index;
   }

   void handleSqlException(SQLException e) throws StageException {
      String formattedError = ErrorInformationRetriever.retrieveErrorCause(e);
      LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_14, e, new Object[]{e.getSQLState(), e.getErrorCode(), e.getMessage(), formattedError}));
      throw new StageException(JdbcErrors.JDBC_14, new Object[]{e.getSQLState(), e.getErrorCode(), e.getMessage(), formattedError, e});
   }

   protected int getOperationCode(Record record, List errorRecords) {
      return this.recordReader.getOperationFromRecord(record, this.defaultOpCode, this.unsupportedAction, errorRecords);
   }

   protected void executeAndAddGeneratedKeysIfNeeded(LinkedList queue, List errorRecords, PreparedStatement statement, Timer queryTimer) throws SQLException {
      if (this.getGeneratedColumnMappings() != null && !this.getGeneratedColumnMappings().isEmpty()) {
         this.executeStatementAndAddGeneratedColumns(queue, errorRecords, statement, queryTimer);
      } else {
         statement.execute();
      }

   }

   protected void executeStatementAndAddGeneratedColumns(LinkedList queue, List errorRecords, PreparedStatement statement, Timer queryTimer) throws SQLException {
      Optional generatedKeysResultSet = this.executeStatementAndGetGeneratedKeys(statement, queryTimer);
      if (generatedKeysResultSet.isPresent()) {
         this.writeGeneratedColumns(statement, queue.iterator(), errorRecords, (ResultSet)generatedKeysResultSet.get());
      }

   }

   private Optional executeStatementAndGetGeneratedKeys(PreparedStatement statement, Timer queryTimer) throws SQLException {
      boolean useGetGeneratedKeys = !this.isMariaDB;
      ResultSet generatedKeys;
      Timer.Context t;
      if (useGetGeneratedKeys) {
         t = queryTimer.time();

         try {
            statement.executeUpdate();
         } catch (Throwable var11) {
            if (t != null) {
               try {
                  t.close();
               } catch (Throwable var9) {
                  var11.addSuppressed(var9);
               }
            }

            throw var11;
         }

         if (t != null) {
            t.close();
         }

         generatedKeys = statement.getGeneratedKeys();
      } else {
         t = queryTimer.time();

         try {
            statement.execute();
         } catch (Throwable var10) {
            if (t != null) {
               try {
                  t.close();
               } catch (Throwable var8) {
                  var10.addSuppressed(var8);
               }
            }

            throw var10;
         }

         if (t != null) {
            t.close();
         }

         generatedKeys = statement.getResultSet();
      }

      return Optional.ofNullable(generatedKeys);
   }

   public void setUseLegacyZonedDatetimeFormatMySQL(boolean useLegacyZonedDatetimeFormatMySQL) {
      this.useLegacyZonedDatetimeFormatMySQL = useLegacyZonedDatetimeFormatMySQL;
   }
}
