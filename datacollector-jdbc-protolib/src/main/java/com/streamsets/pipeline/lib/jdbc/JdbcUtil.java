package com.streamsets.pipeline.lib.jdbc;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Joiner;
import com.google.common.base.Strings;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Multimap;
import com.google.common.util.concurrent.UncheckedExecutionException;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorCodeRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.errordetailsretriever.GenericSQLErrorCodeRetriever;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.jdbc.multithread.ConnectionManager;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.lib.jdbc.multithread.TableContextUtil;
import com.streamsets.pipeline.lib.jdbc.schemawriter.JdbcSchemaWriter;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.jdbc.Groups;
import com.streamsets.pipeline.stage.origin.jdbc.CommonDatabaseHeader;
import com.streamsets.pipeline.stage.origin.jdbc.CommonSourceConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.common.ColumnDescription;
import com.streamsets.pipeline.stage.origin.jdbc.table.QuoteChar;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.util.DriverDataSource;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import microsoft.sql.DateTimeOffset;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.RandomStringGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcUtil {
   private static final String UNESCAPED_MULTIPLE = "%";
   private static final String ESCAPED_MULTIPLE = "/%";
   private static final String UNESCAPED_SINGLE = "_";
   private static final String ESCAPED_SINGLE = "/_";
   private static final String DECIMAL_PATTERN = "^-?\\d+(\\.\\d+)?$";
   public static final Pattern UNESCAPED_SINGLE_PATTERN = Pattern.compile("(?<!\\/)_");
   private static final Logger LOG = LoggerFactory.getLogger(JdbcUtil.class);
   private static final String EL_PREFIX = "${";
   public static final String TABLE_NAME = "tableNameTemplate";
   public static final String SCHEMA_NAME = "schema";
   private static final String[] RDBMS_WITHOUT_SCHEMAS = new String[]{"mysql", "mariadb", "memsql", "teradata"};
   private static final Joiner joiner = Joiner.on(", ");
   private static final Joiner joinerColumn = Joiner.on(" = ?, ");
   private static final Joiner joinerWhereClause = Joiner.on(" = ? AND ");
   private static final Joiner joinerWithQuote = Joiner.on("\", \"");
   private static final Joiner joinerColumnWithQuote = Joiner.on("\" = ?, \"");
   private static final Joiner joinerWhereClauseWithQuote = Joiner.on("\" = ? AND \"");
   private static final Joiner joinerUsingMergeClause = Joiner.on(", ? AS ");
   private static final Joiner joinerUsingMergeClauseWithQuote = Joiner.on("\", ? AS \"");
   private static final Joiner joinerOnMergeClause = Joiner.on(" AND ");
   private static final String[] METADATA_TABLE_TYPE = new String[]{"TABLE", "PARTITIONED TABLE"};
   private static final String[] METADATA_TABLE_VIEW_TYPE = new String[]{"TABLE", "PARTITIONED TABLE", "VIEW"};
   public static final String MIN_OFFSET_VALUE_QUERY = "SELECT MIN(%s) FROM %s";
   public static final String MAX_OFFSET_VALUE_QUERY = "SELECT MAX(%s) FROM %s";
   private static final int MIN_MAX_OFFSET_VALUE_QUERY_RESULT_SET_INDEX = 1;
   public static final int NANOS_TO_MILLIS_ADJUSTMENT = 1000000;
   public static final String FIELD_ATTRIBUTE_NANOSECONDS = "nanoSeconds";
   public static final String USE_LEGACY_ZONED_DATETIME = "useLegacyZonedDatetime";
   private static final Set STRING_TYPES = new HashSet();
   private static final Map STANDARD_DATA_ERROR_SQLSTATES;
   private static final Set ORACLE_DATA_SQLSTATES;
   private static final String MYSQL_GENERAL_ERROR = "HY000";
   private static final Map MYSQL_DATA_ERROR_ERROR_CODES;
   private static final String transientTableName;
   private static final String transientDestTableName;
   private static final String transientOriginTableName;
   private boolean errorParsingSQL = false;
   private ErrorCodeRetriever errorCodeRetriever;

   public static String[] getMetadataTableViewType() {
      return METADATA_TABLE_VIEW_TYPE;
   }

   public JdbcUtil() {
      this.errorCodeRetriever = GenericSQLErrorCodeRetriever.getInstance();
   }

   public JdbcUtil(ErrorCodeRetriever errorCodeRetriever) {
      this.errorCodeRetriever = errorCodeRetriever;
   }

   public boolean isDataError(List customDataSqlCodes, String connectionString, SQLException ex) {
      String sqlState = Strings.nullToEmpty(ex.getSQLState());

      String errorCode;
      for(errorCode = String.valueOf(ex.getErrorCode()); StringUtils.isEmpty(sqlState) && ex.getNextException() != null; errorCode = String.valueOf(ex.getErrorCode())) {
         ex = ex.getNextException();
         sqlState = Strings.nullToEmpty(ex.getSQLState());
      }

      if (customDataSqlCodes.contains(sqlState)) {
         return true;
      } else if (sqlState.equals("HY000") && connectionString.contains(":mysql")) {
         return MYSQL_DATA_ERROR_ERROR_CODES.containsKey(errorCode);
      } else if (connectionString.contains(":oracle:") && ORACLE_DATA_SQLSTATES.contains(sqlState)) {
         return true;
      } else {
         return sqlState.length() >= 2 && STANDARD_DATA_ERROR_SQLSTATES.containsKey(sqlState.substring(0, 2));
      }
   }

   private String getCatalog(Connection connection, String schema) {
      String catalog = null;

      try {
         if (Strings.isNullOrEmpty(schema)) {
            catalog = connection.getCatalog();
         } else {
            String name = connection.getMetaData().getDatabaseProductName().toLowerCase();
            String[] var10 = RDBMS_WITHOUT_SCHEMAS;
            int var6 = var10.length;

            for(int var7 = 0; var7 < var6; ++var7) {
               String d = var10[var7];
               if (name.contains(d)) {
                  catalog = schema;
                  break;
               }
            }

            if (catalog == null) {
               catalog = connection.getCatalog();
            }
         }

         return catalog;
      } catch (SQLException var9) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var9);
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_209, var9, new Object[]{errorInformation}));
         throw new StageException(JdbcErrors.JDBC_209, new Object[]{errorInformation});
      }
   }

   public ResultSet getColumnMetadata(Connection connection, String schema, String tableName) {
      String database;
      try {
         DatabaseMetaData metadata = connection.getMetaData();
         database = connection.getMetaData().getDatabaseProductName();
         ManagedResultSet resultSet;
         if ("Oracle".equals(database) && !StringUtils.isBlank(schema) && !StringUtils.isBlank(tableName) && this.isPlain(schema) && this.isPlain(tableName)) {
            try {
               PreparedStatement statement = connection.prepareStatement(JdbcUtilStatement.GET_COLUMNS.statement());
               statement.setString(1, this.toPlain(schema));
               statement.setString(2, this.toPlain(tableName));
               resultSet = new ManagedResultSet(statement, statement.executeQuery());
            } catch (Exception var8) {
               resultSet = new ManagedResultSet(null, metadata.getColumns(this.getCatalog(connection, schema), schema, tableName, null));
            }
         } else {
            resultSet = new ManagedResultSet(null, metadata.getColumns(this.getCatalog(connection, schema), schema, tableName, null));
         }

         return resultSet;
      } catch (SQLException var9) {
         database = ErrorInformationRetriever.retrieveErrorCause(var9);
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_09, var9, new Object[]{tableName, database}));
         throw new StageException(JdbcErrors.JDBC_09, new Object[]{tableName, database});
      }
   }

   private boolean isPlain(String string) {
      return !string.contains("%") && (!string.contains("/_") || string.contains("/_") && !UNESCAPED_SINGLE_PATTERN.matcher(string).find());
   }

   private String toPlain(String string) {
      return string.replace("/_", "_").replace("/%", "%");
   }

   public ResultSet getTableAndViewMetadata(Connection connection, String schema, String tableName) throws SQLException {
      return connection.getMetaData().getTables(this.getCatalog(connection, schema), schema, tableName, METADATA_TABLE_VIEW_TYPE);
   }

   public ResultSet getTableMetadata(Connection connection, String schema, String tableName) throws SQLException {
      DatabaseMetaData metadata = connection.getMetaData();
      return metadata.getTables(this.getCatalog(connection, schema), schema, tableName, METADATA_TABLE_TYPE);
   }

   public List getPrimaryKeys(Connection connection, String schema, String tableName) {
      List keys = new ArrayList();

      try {
         DatabaseMetaData metadata = connection.getMetaData();

         try {
            ResultSet result = metadata.getPrimaryKeys(this.getCatalog(connection, schema), schema, tableName);

            try {
               while(result.next()) {
                  keys.add(result.getString(JdbcDatabaseMetaDataColumn.COLUMN_NAME.getLabel()));
               }
            } catch (Throwable var10) {
               if (result != null) {
                  try {
                     result.close();
                  } catch (Throwable var9) {
                     var10.addSuppressed(var9);
                  }
               }

               throw var10;
            }

            if (result != null) {
               result.close();
            }

            return keys;
         } catch (SQLException var11) {
            String formattedError = ErrorInformationRetriever.retrieveErrorCause(var11);
            LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_17, var11, new Object[]{tableName, formattedError}));
            throw new StageException(JdbcErrors.JDBC_17, new Object[]{tableName, formattedError});
         }
      } catch (SQLException var12) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var12);
         ErrorCode errorCode = this.errorCodeRetriever.getErrorCodeFromException(var12);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var12, new Object[]{errorInformation}));
         throw new StageException(errorCode, new Object[]{errorInformation, var12});
      }
   }

   public String getSearchStringEscape(Connection connection) throws SQLException {
      return connection.getMetaData().getSearchStringEscape();
   }

   public static Map getMinimumOffsetValues(DatabaseVendor vendor, Connection connection, String schema, String tableName, QuoteChar quoteChar, Collection offsetColumnNames) throws SQLException {
      return getMinMaxOffsetValueHelper("SELECT MIN(%s) FROM %s", vendor, connection, schema, tableName, quoteChar, offsetColumnNames);
   }

   public static Map getMaximumOffsetValues(DatabaseVendor vendor, Connection connection, String schema, String tableName, QuoteChar quoteChar, Collection offsetColumnNames) throws SQLException {
      return getMinMaxOffsetValueHelper("SELECT MAX(%s) FROM %s", vendor, connection, schema, tableName, quoteChar, offsetColumnNames);
   }

   private static long getEpochMillisFromSqlDate(Date date) {
      return date.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
   }

   private static long getEpochMillisFromSqlTime(Time time) {
      return (long)time.toLocalTime().toSecondOfDay() * 1000L;
   }

   private static Map getMinMaxOffsetValueHelper(String minMaxQuery, DatabaseVendor vendor, Connection connection, String schema, String tableName, QuoteChar quoteChar, Collection offsetColumnNames) throws SQLException {
      Map minMaxOffsetValues = new HashMap();
      String qualifiedTableName = TableContextUtil.getQuotedQualifiedTableName(schema, tableName, quoteChar.getQuoteCharacter());
      Iterator var9 = offsetColumnNames.iterator();

      while(var9.hasNext()) {
         String offsetColumn = (String)var9.next();
         String quoteCharLeft = quoteChar.getQuoteCharacter();
         String quoteCharRight = quoteChar.getQuoteCharacter().equals("[") ? "]" : quoteChar.getQuoteCharacter();
         String qualifiedOffsetColumn = TableContextUtil.getQuotedObjectName(offsetColumn, quoteCharLeft, quoteCharRight);
         String minMaxOffsetQuery = String.format(minMaxQuery, qualifiedOffsetColumn, qualifiedTableName);
         LOG.debug("Issuing {} offset query: {}", minMaxQuery.equals("SELECT MIN(%s) FROM %s") ? "MINIMUM" : "MAXIMUM", minMaxOffsetQuery);
         Statement st = connection.createStatement();

         try {
            ResultSet rs = st.executeQuery(minMaxOffsetQuery);

            try {
               if (rs.next()) {
                  String minMaxValue = null;
                  int colType = rs.getMetaData().getColumnType(1);
                  switch (vendor) {
                     case ORACLE:
                        if (((Set)TableContextUtil.VENDOR_PARTITIONABLE_TYPES.get(DatabaseVendor.ORACLE)).contains(colType)) {
                           switch (colType) {
                              case -102:
                              case -101:
                                 OffsetDateTime offsetDateTime = (OffsetDateTime)rs.getObject(1, OffsetDateTime.class);
                                 if (offsetDateTime != null) {
                                    minMaxValue = offsetDateTime.toZonedDateTime().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                                 }
                                 break;
                              default:
                                 throw new IllegalStateException(Utils.format("Unexpected type: {}", new Object[]{colType}));
                           }
                        }
                        break;
                     case SQL_SERVER:
                        if (((Set)TableContextUtil.VENDOR_PARTITIONABLE_TYPES.get(DatabaseVendor.SQL_SERVER)).contains(colType) && colType == -155) {
                           DateTimeOffset dateTimeOffset = (DateTimeOffset)rs.getObject(1, DateTimeOffset.class);
                           if (dateTimeOffset != null) {
                              minMaxValue = dateTimeOffset.getOffsetDateTime().toZonedDateTime().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                           }
                        }
                  }

                  if (minMaxValue == null) {
                     switch (colType) {
                        case 91:
                           Date date = rs.getDate(1);
                           if (date != null) {
                              minMaxValue = String.valueOf(getEpochMillisFromSqlDate(date));
                           }
                           break;
                        case 92:
                           Time time = rs.getTime(1);
                           if (time != null) {
                              minMaxValue = String.valueOf(getEpochMillisFromSqlTime(time));
                           }
                           break;
                        case 93:
                           Timestamp timestamp = rs.getTimestamp(1);
                           if (timestamp != null) {
                              Instant instant = timestamp.toInstant();
                              minMaxValue = String.valueOf(instant.toEpochMilli());
                           }
                           break;
                        default:
                           minMaxValue = rs.getString(1);
                     }
                  }

                  if (minMaxValue != null) {
                     minMaxOffsetValues.put(offsetColumn, minMaxValue);
                  }
               } else {
                  LOG.warn("Unable to get minimum / maximum offset value using query {}; result set had no rows", minMaxOffsetQuery);
               }
            } catch (Throwable var25) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var24) {
                     var25.addSuppressed(var24);
                  }
               }

               throw var25;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var26) {
            if (st != null) {
               try {
                  st.close();
               } catch (Throwable var23) {
                  var26.addSuppressed(var23);
               }
            }

            throw var26;
         }

         if (st != null) {
            st.close();
         }
      }

      return minMaxOffsetValues;
   }

   public Set getReferredTables(Connection connection, String schema, String tableName) throws SQLException {
      DatabaseMetaData metadata = connection.getMetaData();
      ResultSet result = metadata.getImportedKeys(this.getCatalog(connection, schema), schema, tableName);
      Set referredTables = new HashSet();

      while(result.next()) {
         referredTables.add(result.getString(JdbcDatabaseMetaDataImportedKey.PKTABLE_NAME.getLabel()));
      }

      return referredTables;
   }

   public void setColumnSpecificHeaders(Record record, Set knownTableNames, ResultSetMetaData metaData, String jdbcNameSpacePrefix) throws SQLException {
      Record.Header header = record.getHeader();
      Set tableNames = new HashSet();

      for(int i = 1; i <= metaData.getColumnCount(); ++i) {
         header.setAttribute(jdbcNameSpacePrefix + metaData.getColumnLabel(i) + ".jdbcType", String.valueOf(metaData.getColumnType(i)));
         switch (metaData.getColumnType(i)) {
            case 2:
            case 3:
               header.setAttribute(jdbcNameSpacePrefix + metaData.getColumnLabel(i) + ".scale", String.valueOf(metaData.getScale(i)));
               header.setAttribute(jdbcNameSpacePrefix + metaData.getColumnLabel(i) + ".precision", String.valueOf(metaData.getPrecision(i)));
         }

         String tableName = metaData.getTableName(i);
         if (StringUtils.isNotEmpty(tableName)) {
            tableNames.add(tableName);
         }
      }

      if (tableNames.isEmpty()) {
         tableNames.addAll(knownTableNames);
      }

      header.setAttribute(jdbcNameSpacePrefix + "tables", Joiner.on(",").join(tableNames));
   }

   public String getDatabaseVendor(Connection connection) {
      String databaseVendor = null;

      try {
         databaseVendor = connection.getMetaData().getDatabaseProductName();
         return databaseVendor;
      } catch (SQLException var6) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var6);
         ErrorCode errorCode = this.errorCodeRetriever.getErrorCodeFromException(var6);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var6, new Object[]{errorInformation}));
         throw new StageException(errorCode, new Object[]{errorInformation, var6});
      }
   }

   private String getClobString(Clob data, int maxClobSize) throws IOException, SQLException {
      if (data == null) {
         return null;
      } else {
         StringBuilder sb = new StringBuilder();
         int bufLen = 1024;
         char[] cbuf = new char[bufLen];
         long maxRemaining = (long)maxClobSize;
         Reader r = data.getCharacterStream();

         int count;
         try {
            while((count = r.read(cbuf)) > -1 && maxRemaining > 0L) {
               if ((long)count > maxRemaining) {
                  count = (int)maxRemaining;
               }

               sb.append(cbuf, 0, count);
               maxRemaining -= (long)count;
            }
         } catch (Throwable var13) {
            if (r != null) {
               try {
                  r.close();
               } catch (Throwable var12) {
                  var13.addSuppressed(var12);
               }
            }

            throw var13;
         }

         if (r != null) {
            r.close();
         }

         return sb.toString();
      }
   }

   private byte[] getBlobBytes(Blob data, int maxBlobSize) throws IOException, SQLException {
      if (data == null) {
         return null;
      } else {
         ByteArrayOutputStream os = new ByteArrayOutputStream();
         int bufLen = 1024;
         byte[] buf = new byte[bufLen];
         long maxRemaining = (long)maxBlobSize;
         InputStream is = data.getBinaryStream();

         int count;
         try {
            while((count = is.read(buf)) > -1 && maxRemaining > 0L) {
               if ((long)count > maxRemaining) {
                  count = (int)maxRemaining;
               }

               os.write(buf, 0, count);
               maxRemaining -= (long)count;
            }
         } catch (Throwable var13) {
            if (is != null) {
               try {
                  is.close();
               } catch (Throwable var12) {
                  var13.addSuppressed(var12);
               }
            }

            throw var13;
         }

         if (is != null) {
            is.close();
         }

         return os.toByteArray();
      }
   }

   public Field resultToField(ResultSetMetaData md, ResultSet rs, int columnIndex, int maxClobSize, int maxBlobSize, UnknownTypeAction unknownTypeAction) throws SQLException, IOException, StageException {
      return this.resultToField(md, rs, columnIndex, maxClobSize, maxBlobSize, DataType.USE_COLUMN_TYPE, unknownTypeAction, false, DatabaseVendor.UNKNOWN);
   }

   public Field resultToField(ResultSetMetaData md, ResultSet rs, int columnIndex, int maxClobSize, int maxBlobSize, DataType userSpecifiedType, UnknownTypeAction unknownTypeAction, boolean timestampToString, DatabaseVendor vendor) throws SQLException, IOException, StageException {
      Field field;
      if (userSpecifiedType != DataType.USE_COLUMN_TYPE) {
         field = Field.create(Type.valueOf(userSpecifiedType.getLabel()), rs.getObject(columnIndex));
      } else {
         if (vendor == DatabaseVendor.ORACLE) {
            switch (md.getColumnType(columnIndex)) {
               case -102:
               case -101:
                  ZonedDateTime zonedDateTime = (ZonedDateTime)rs.getObject(columnIndex, ZonedDateTime.class);
                  if (zonedDateTime == null) {
                     return timestampToString ? Field.create(Type.STRING, null) : Field.create(Type.ZONED_DATETIME, null);
                  }

                  if (timestampToString) {
                     return Field.create(Type.STRING, zonedDateTime.toString());
                  }

                  return Field.create(Type.ZONED_DATETIME, zonedDateTime);
               case 100:
                  float floatValue = rs.getFloat(columnIndex);
                  return Field.create(Type.FLOAT, rs.wasNull() ? null : floatValue);
               case 101:
                  double doubleValue = rs.getDouble(columnIndex);
                  return Field.create(Type.DOUBLE, rs.wasNull() ? null : doubleValue);
               case 2009:
                  SQLXML xml = rs.getSQLXML(columnIndex);
                  return Field.create(Type.STRING, xml == null ? null : xml.getString());
            }
         } else if (vendor == DatabaseVendor.SQL_SERVER) {
            if (md.getColumnType(columnIndex) == -155) {
               DateTimeOffset dateTimeOffset = (DateTimeOffset)rs.getObject(columnIndex, DateTimeOffset.class);
               if (dateTimeOffset == null) {
                  return timestampToString ? Field.create(Type.STRING, null) : Field.create(Type.ZONED_DATETIME, null);
               }

               if (timestampToString) {
                  return Field.create(Type.STRING, dateTimeOffset.toString());
               }

               return Field.create(Type.ZONED_DATETIME, dateTimeOffset.getOffsetDateTime().toZonedDateTime());
            }
         } else if (vendor.isOneOf(DatabaseVendor.MYSQL, DatabaseVendor.MARIADB)) {
            int columnType = md.getColumnType(columnIndex);
            String columnTypeName = md.getColumnTypeName(columnIndex);
            if (columnType == 5 && columnTypeName.endsWith("UNSIGNED")) {
               int value = rs.getInt(columnIndex);
               return Field.create(Type.INTEGER, rs.wasNull() ? null : value);
            }

            if (columnType == 4 && columnTypeName.endsWith("UNSIGNED")) {
               long value = rs.getLong(columnIndex);
               return Field.create(Type.LONG, rs.wasNull() ? null : value);
            }

            if (columnType == -5 && columnTypeName.endsWith("UNSIGNED")) {
               BigDecimal value = rs.getBigDecimal(columnIndex);
               return Field.create(Type.DECIMAL, rs.wasNull() ? null : value);
            }
         } else if (vendor == DatabaseVendor.CONNX) {
            switch (md.getColumnType(columnIndex)) {
               case -16:
               case -15:
               case -9:
               case -1:
               case 1:
               case 12:
                  String stringValue = rs.getString(columnIndex);
                  return Field.create(Type.STRING, rs.wasNull() ? null : stringValue);
               case -14:
               case -13:
               case -12:
               case -11:
               case -10:
               case -8:
               case -5:
               case -4:
               case -3:
               case -2:
               case 0:
               case 2:
               case 3:
               case 9:
               case 10:
               case 11:
               case 13:
               case 14:
               case 15:
               default:
                  break;
               case -7:
               case 16:
                  boolean boolValue = rs.getBoolean(columnIndex);
                  return Field.create(Type.BOOLEAN, rs.wasNull() ? null : boolValue);
               case -6:
               case 5:
                  short shortValue = rs.getShort(columnIndex);
                  return Field.create(Type.SHORT, rs.wasNull() ? null : shortValue);
               case 4:
                  int intValue = rs.getInt(columnIndex);
                  return Field.create(Type.INTEGER, rs.wasNull() ? null : intValue);
               case 6:
               case 7:
                  float floatValue = rs.getFloat(columnIndex);
                  return Field.create(Type.FLOAT, rs.wasNull() ? null : floatValue);
               case 8:
                  double doubleValue = rs.getDouble(columnIndex);
                  return Field.create(Type.DOUBLE, rs.wasNull() ? null : doubleValue);
            }
         }

         switch (md.getColumnType(columnIndex)) {
            case -16:
            case -15:
            case -9:
            case -1:
            case 1:
            case 12:
               field = Field.create(Type.STRING, rs.getObject(columnIndex));
               break;
            case -8:
               RowId rowid = rs.getRowId(columnIndex);
               field = Field.create(Type.STRING, rowid == null ? null : rowid.toString());
               break;
            case -7:
            case 16:
               field = Field.create(Type.BOOLEAN, rs.getObject(columnIndex));
               break;
            case -6:
            case 5:
               field = Field.create(Type.SHORT, rs.getObject(columnIndex));
               break;
            case -5:
               field = Field.create(Type.LONG, rs.getObject(columnIndex));
               break;
            case -4:
            case -3:
            case -2:
               field = Field.create(Type.BYTE_ARRAY, rs.getBytes(columnIndex));
               break;
            case 0:
            case 70:
            case 1111:
            case 2000:
            case 2001:
            case 2002:
            case 2003:
            case 2006:
            case 2009:
            default:
               if (unknownTypeAction == null) {
                  return null;
               }

               switch (unknownTypeAction) {
                  case STOP_PIPELINE:
                     throw new StageException(JdbcErrors.JDBC_37, new Object[]{md.getColumnType(columnIndex), md.getColumnLabel(columnIndex)});
                  case CONVERT_TO_STRING:
                     Object value = rs.getObject(columnIndex);
                     if (value != null) {
                        field = Field.create(Type.STRING, rs.getObject(columnIndex).toString());
                     } else {
                        field = Field.create(Type.STRING, null);
                     }

                     return field;
                  default:
                     throw new IllegalStateException("Unknown action: " + unknownTypeAction);
               }
            case 2:
            case 3:
               field = Field.create(Type.DECIMAL, rs.getBigDecimal(columnIndex));
               field.setAttribute("scale", String.valueOf(rs.getMetaData().getScale(columnIndex)));
               field.setAttribute("precision", String.valueOf(rs.getMetaData().getPrecision(columnIndex)));
               break;
            case 4:
               field = Field.create(Type.INTEGER, rs.getObject(columnIndex));
               break;
            case 6:
            case 7:
               field = Field.create(Type.FLOAT, rs.getObject(columnIndex));
               break;
            case 8:
               field = Field.create(Type.DOUBLE, rs.getObject(columnIndex));
               break;
            case 91:
               field = Field.create(Type.DATE, rs.getDate(columnIndex));
               break;
            case 92:
               field = Field.create(Type.TIME, rs.getObject(columnIndex));
               break;
            case 93:
               Timestamp timestamp = rs.getTimestamp(columnIndex);
               if (timestampToString) {
                  field = Field.create(Type.STRING, timestamp == null ? null : timestamp.toString());
               } else {
                  field = Field.create(Type.DATETIME, timestamp);
                  if (timestamp != null) {
                     setNanosecondsinAttribute(timestamp.getNanos(), field);
                  }
               }
               break;
            case 2004:
               field = Field.create(Type.BYTE_ARRAY, this.getBlobBytes(rs.getBlob(columnIndex), maxBlobSize));
               break;
            case 2005:
            case 2011:
               field = Field.create(Type.STRING, this.getClobString(rs.getClob(columnIndex), maxClobSize));
               break;
            case 2013:
               OffsetTime offsetTime = (OffsetTime)rs.getObject(columnIndex, OffsetTime.class);
               field = Field.create(Type.TIME, java.util.Date.from(offsetTime.atDate(LocalDate.MIN).toInstant()));
               break;
            case 2014:
               OffsetDateTime offsetDateTime = (OffsetDateTime)rs.getObject(columnIndex, OffsetDateTime.class);
               field = Field.create(Type.ZONED_DATETIME, offsetDateTime.toZonedDateTime());
         }
      }

      return field;
   }

   public boolean getErrorParsingSQL() {
      return this.errorParsingSQL;
   }

   public static void setNanosecondsinAttribute(int nanoseconds, Field field) {
      long actualNanos = (long)(nanoseconds % 1000000);
      if (actualNanos > 0L) {
         field.setAttribute("nanoSeconds", String.valueOf(actualNanos));
      }

   }

   public LinkedHashMap resultSetToFields(ResultSet rs, int maxClobSize, int maxBlobSize, Map columnsToTypes, ErrorRecordHandler errorRecordHandler, UnknownTypeAction unknownTypeAction, DatabaseVendor vendor) throws SQLException, StageException {
      return this.resultSetToFields(rs, maxClobSize, maxBlobSize, columnsToTypes, errorRecordHandler, unknownTypeAction, null, false, vendor);
   }

   public LinkedHashMap resultSetToFields(ResultSet rs, CommonSourceConfigBean commonSourceBean, ErrorRecordHandler errorRecordHandler, UnknownTypeAction unknownTypeAction, DatabaseVendor vendor) throws SQLException, StageException {
      return this.resultSetToFields(rs, commonSourceBean.maxClobSize, commonSourceBean.maxBlobSize, Collections.emptyMap(), errorRecordHandler, unknownTypeAction, null, commonSourceBean.convertTimestampToString, vendor);
   }

   public LinkedHashMap resultSetToFields(ResultSet rs, CommonSourceConfigBean commonSourceBean, ErrorRecordHandler errorRecordHandler, UnknownTypeAction unknownTypeAction, Set recordHeader, DatabaseVendor vendor) throws SQLException, StageException {
      return this.resultSetToFields(rs, commonSourceBean.maxClobSize, commonSourceBean.maxBlobSize, Collections.emptyMap(), errorRecordHandler, unknownTypeAction, recordHeader, commonSourceBean.convertTimestampToString, vendor);
   }

   public LinkedHashMap resultSetToFields(ResultSet rs, int maxClobSize, int maxBlobSize, Map columnsToTypes, ErrorRecordHandler errorRecordHandler, UnknownTypeAction unknownTypeAction, Set recordHeader, boolean timestampToString, DatabaseVendor vendor) throws SQLException, StageException {
      this.errorParsingSQL = false;
      ResultSetMetaData md = rs.getMetaData();
      LinkedHashMap fields = new LinkedHashMap(md.getColumnCount());

      for(int i = 1; i <= md.getColumnCount(); ++i) {
         String columnName = null;
         Object value = null;
         int columnType = -1;

         try {
            columnName = md.getColumnName(i);

            try {
               rs.getObject(i);
            } catch (Exception var18) {
               LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_05, var18, new Object[]{columnName, var18.getMessage()}));
            }

            md.getColumnType(i);
            if (recordHeader == null || !recordHeader.contains(md.getColumnName(i))) {
               DataType dataType = (DataType)columnsToTypes.get(md.getColumnName(i));
               Field field = this.resultToField(md, rs, i, maxClobSize, maxBlobSize, dataType == null ? DataType.USE_COLUMN_TYPE : dataType, unknownTypeAction, timestampToString, vendor);
               fields.put(md.getColumnLabel(i), field);
            }
         } catch (IOException var19) {
            LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_03, var19, new Object[]{columnName, Integer.valueOf(columnType), value, var19.getMessage()}));
            errorRecordHandler.onError(JdbcErrors.JDBC_03, new Object[]{columnName, Integer.valueOf(columnType), value, var19});
         } catch (IllegalArgumentException | SQLException var20) {
            LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_03, var20, new Object[]{columnName, Integer.valueOf(columnType), value, var20.getMessage()}));
            errorRecordHandler.onError(JdbcErrors.JDBC_03, new Object[]{columnName, Integer.valueOf(columnType), value, var20});
            this.errorParsingSQL = true;
            return fields;
         }
      }

      this.errorParsingSQL = false;
      return fields;
   }

   @VisibleForTesting
   public HikariConfig createDataSourceConfig(HikariPoolConfigBean hikariConfigBean, boolean autoCommit, boolean readOnly) throws StageException {
      HikariConfig config = new HikariConfig();
      config.setJdbcUrl(hikariConfigBean.getConnectionString());
      if (hikariConfigBean.useCredentials()) {
         String fieldBeingProcessed = "username";

         try {
            config.setUsername(hikariConfigBean.getUsername().get());
            fieldBeingProcessed = "password";
            config.setPassword(hikariConfigBean.getPassword().get());
         } catch (Exception var9) {
            LOG.error(ErrorLogFormatter.formatException(JdbcInitErrors.JDBC_INIT_02, var9, new Object[]{fieldBeingProcessed, var9.getMessage()}));
            throw new StageException(JdbcInitErrors.JDBC_INIT_02, new Object[]{fieldBeingProcessed, var9});
         }
      }

      config.setAutoCommit(autoCommit);
      config.setReadOnly(readOnly);
      config.setMaximumPoolSize(hikariConfigBean.getMaximumPoolSize());
      config.setMinimumIdle(hikariConfigBean.minIdle);
      config.setConnectionTimeout((long)hikariConfigBean.connectionTimeout * 1000L);
      config.setIdleTimeout((long)hikariConfigBean.idleTimeout * 1000L);
      config.setMaxLifetime((long)hikariConfigBean.maxLifetime * 1000L);

      try {
         if (!StringUtils.isEmpty(hikariConfigBean.driverClassName)) {
            config.setDriverClassName(hikariConfigBean.driverClassName);
         }

         Properties properties = new Properties();
         if (hikariConfigBean.useCredentials()) {
            properties.put("user", config.getUsername());
            properties.put("password", config.getPassword());
         }

         String driverName = hikariConfigBean.getDriverName(hikariConfigBean.getConnectionString(), properties);
         if (!StringUtils.isEmpty(driverName)) {
            config.setDriverClassName(driverName);
         }
      } catch (RuntimeException var7) {
         LOG.error(ErrorLogFormatter.formatException(JdbcInitErrors.JDBC_INIT_03, var7, new Object[]{hikariConfigBean.driverClassName, var7.getMessage()}));
         throw new StageException(JdbcInitErrors.JDBC_INIT_03, new Object[]{hikariConfigBean.driverClassName, var7});
      } catch (SQLException var8) {
         LOG.error(ErrorLogFormatter.formatException(JdbcInitErrors.JDBC_INIT_03, var8, new Object[]{hikariConfigBean.driverClassName, var8.getMessage()}));
      }

      if (!StringUtils.isEmpty(hikariConfigBean.connectionTestQuery)) {
         config.setConnectionTestQuery(hikariConfigBean.connectionTestQuery);
      }

      if (hikariConfigBean.transactionIsolation != TransactionIsolationLevel.DEFAULT) {
         config.setTransactionIsolation(hikariConfigBean.transactionIsolation.name());
      }

      if (StringUtils.isNotEmpty(hikariConfigBean.initialQuery)) {
         config.setConnectionInitSql(hikariConfigBean.initialQuery);
      }

      config.setDataSourceProperties(hikariConfigBean.getDriverProperties());
      if (!this.containsSslConfig(hikariConfigBean) && !hikariConfigBean.getVendor().getDefaultSslConfiguration().isEmpty() && hikariConfigBean.getDisableSsl()) {
         Map<String, Object> var10000 = hikariConfigBean.getVendor().getDefaultSslConfiguration();
         Objects.requireNonNull(config);
         var10000.forEach(config::addDataSourceProperty);
      }

      return config;
   }

   private boolean containsSslConfig(HikariPoolConfigBean hikariConfigBean) {
      boolean foundSslConfig = false;
      Iterator var3 = hikariConfigBean.getVendor().getDefaultSslConfiguration().keySet().iterator();

      while(var3.hasNext()) {
         String config = (String)var3.next();
         if (hikariConfigBean.getConnectionString().contains(config) || hikariConfigBean.getDriverProperties().containsKey(config)) {
            foundSslConfig = true;
            break;
         }
      }

      return foundSslConfig;
   }

   public HikariDataSource createDataSourceForWrite(HikariPoolConfigBean hikariConfigBean, String schemaNameTemplate, String tableNameTemplate, String schemaTemplateConfigName, String tableNameTemplateConfigName, boolean caseSensitive, List issues, List customMappings, String customMappingsConfigName, Stage.Context context, boolean tableAutoCreate) throws SQLException, StageException {
      HikariConfig config = this.createDataSourceConfig(hikariConfigBean, hikariConfigBean.isAutoCommit(), false);

      String databaseName;
      try {
         new DriverDataSource(config.getJdbcUrl(), config.getDriverClassName(), config.getDataSourceProperties(), config.getUsername(), config.getPassword());
      } catch (RuntimeException var24) {
         databaseName = ErrorInformationRetriever.retrieveErrorCause(var24);
         LOG.error(ErrorLogFormatter.formatException(JdbcInitErrors.JDBC_INIT_00, var24, new Object[]{config.getJdbcUrl(), databaseName}));
         throw new StageException(JdbcInitErrors.JDBC_INIT_00, new Object[]{config.getJdbcUrl(), databaseName});
      }

      HikariDataSource dataSource;
      String errorInformation;
      try {
         dataSource = new HikariDataSource(config);
      } catch (RuntimeException var25) {
         Throwable cause = var25.getCause() != null ? var25.getCause() : var25;
         errorInformation = ErrorInformationRetriever.retrieveErrorCause((Throwable)cause);
         ErrorCode errorCode = cause instanceof SQLException ? this.errorCodeRetriever.getErrorCodeFromException((SQLException)cause) : JdbcInitErrors.JDBC_INIT_01;
         if (errorCode == this.errorCodeRetriever.getDefaultConnectionErrorCode()) {
            errorCode = JdbcInitErrors.JDBC_INIT_01;
         }

         LOG.error(ErrorLogFormatter.formatException((ErrorCode)errorCode, var25, new Object[]{errorInformation}));
         throw new StageException((ErrorCode)errorCode, new Object[]{errorInformation});
      }

      if (this.isPlainString(schemaNameTemplate)) {
         DatabaseVendor vendor = hikariConfigBean.getVendor();
         if (!Strings.isNullOrEmpty(schemaNameTemplate) && vendor.isOneOf(DatabaseVendor.MYSQL, DatabaseVendor.MARIADB)) {
            databaseName = getDatabaseNameFromCxnString(hikariConfigBean.getConnectionString());
            if (!Strings.isNullOrEmpty(databaseName) && !schemaNameTemplate.equals(databaseName)) {
               issues.add(context.createConfigIssue(Groups.JDBC.name(), schemaTemplateConfigName, JdbcInitErrors.JDBC_INIT_38, new Object[]{vendor.toString()}));
            }
         }

         if (this.isPlainString(tableNameTemplate) && !tableAutoCreate) {
            try {
               Connection connection = dataSource.getConnection();

               try {
                  ResultSet res = this.getTableMetadata(connection, schemaNameTemplate, tableNameTemplate);

                  try {
                     if (!res.next()) {
                        issues.add(context.createConfigIssue(Groups.JDBC.name(), tableNameTemplateConfigName, JdbcErrors.JDBC_16, new Object[]{tableNameTemplate}));
                     } else {
                        res.close();

                        try {
                           ResultSet columns = this.getColumnMetadata(connection, schemaNameTemplate, tableNameTemplate);

                           try {
                              Set columnNames = new HashSet();

                              while(columns.next()) {
                                 columnNames.add(columns.getString(4));
                              }

                              Iterator var19 = customMappings.iterator();

                              while(var19.hasNext()) {
                                 JdbcFieldColumnParamMapping customMapping = (JdbcFieldColumnParamMapping)var19.next();
                                 if (customMapping.columnName.isEmpty()) {
                                    LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_06, new Object[0]));
                                    issues.add(context.createConfigIssue(Groups.JDBC.name(), customMappingsConfigName, JdbcInitErrors.JDBC_INIT_06, new Object[0]));
                                 }

                                 if (!columnNames.contains(customMapping.columnName)) {
                                    LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_05, new Object[]{customMapping.field, customMapping.columnName}));
                                    issues.add(context.createConfigIssue(Groups.JDBC.name(), customMappingsConfigName, JdbcInitErrors.JDBC_INIT_05, new Object[]{customMapping.field, customMapping.columnName}));
                                 }
                              }
                           } catch (Throwable var26) {
                              if (columns != null) {
                                 try {
                                    columns.close();
                                 } catch (Throwable var23) {
                                    var26.addSuppressed(var23);
                                 }
                              }

                              throw var26;
                           }

                           if (columns != null) {
                              columns.close();
                           }
                        } catch (SQLException var27) {
                           errorInformation = ErrorInformationRetriever.retrieveErrorCause(var27);
                           LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_09, var27, new Object[]{tableNameTemplate, errorInformation}));
                           throw new StageException(JdbcErrors.JDBC_09, new Object[]{tableNameTemplate, errorInformation});
                        }
                     }
                  } catch (Throwable var28) {
                     if (res != null) {
                        try {
                           res.close();
                        } catch (Throwable var22) {
                           var28.addSuppressed(var22);
                        }
                     }

                     throw var28;
                  }

                  if (res != null) {
                     res.close();
                  }
               } catch (Throwable var29) {
                  if (connection != null) {
                     try {
                        connection.close();
                     } catch (Throwable var21) {
                        var29.addSuppressed(var21);
                     }
                  }

                  throw var29;
               }

               if (connection != null) {
                  connection.close();
               }
            } catch (SQLException var30) {
               errorInformation = ErrorInformationRetriever.retrieveErrorCause(var30);
               ErrorCode errorCode = this.errorCodeRetriever.getErrorCodeFromException(var30);
               LOG.error(ErrorLogFormatter.formatException(errorCode, var30, new Object[]{errorInformation}));
               throw new StageException(errorCode, new Object[]{errorInformation, var30});
            }
         }
      }

      return dataSource;
   }

   public HikariDataSource createDataSourceForRead(HikariPoolConfigBean hikariConfigBean) {
      HikariConfig config = this.createDataSourceConfig(hikariConfigBean, hikariConfigBean.isAutoCommit(), hikariConfigBean.readOnly);

      try {
         new DriverDataSource(config.getJdbcUrl(), config.getDriverClassName(), config.getDataSourceProperties(), config.getUsername(), config.getPassword());
      } catch (RuntimeException var8) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var8);
         LOG.error(ErrorLogFormatter.formatException(JdbcInitErrors.JDBC_INIT_00, var8, new Object[]{config.getJdbcUrl(), errorInformation}));
         throw new StageException(JdbcInitErrors.JDBC_INIT_00, new Object[]{config.getJdbcUrl(), errorInformation});
      }

      try {
         HikariDataSource dataSource = new HikariDataSource(config);
         return dataSource;
      } catch (RuntimeException var9) {
         Throwable cause = var9.getCause() != null ? var9.getCause() : var9;
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause((Throwable)cause);
         ErrorCode errorCode = cause instanceof SQLException ? this.errorCodeRetriever.getErrorCodeFromException((SQLException)cause) : JdbcInitErrors.JDBC_INIT_01;
         if (errorCode == this.errorCodeRetriever.getDefaultConnectionErrorCode()) {
            errorCode = JdbcInitErrors.JDBC_INIT_01;
         }

         LOG.error(ErrorLogFormatter.formatException((ErrorCode)errorCode, var9, new Object[]{errorInformation}));
         throw new StageException((ErrorCode)errorCode, new Object[]{errorInformation});
      }
   }

   public void closeQuietly(AutoCloseable c) {
      try {
         if (null != c) {
            c.close();
         }
      } catch (Exception var3) {
      }

   }

   public void write(Batch batch, SchemaTableClassifier schemaTableClassifier, LoadingCache recordWriters, ErrorRecordHandler errorRecordHandler, boolean perRecord, JdbcTableCreator tableCreator) {
      Multimap partitions = schemaTableClassifier.classify(batch);
      Iterator var8 = partitions.keySet().iterator();

      while(var8.hasNext()) {
         SchemaAndTable key = (SchemaAndTable)var8.next();
         tableCreator.create(key.getSchemaName(), key.getTableName());
         Iterator recordIterator = partitions.get(key).iterator();
         this.write((Iterator)recordIterator, (Object)key, recordWriters, errorRecordHandler, perRecord);
      }

   }

   public void write(Batch batch, SchemaTableClassifier schemaTableClassifier, LoadingCache recordWriters, ErrorRecordHandler errorRecordHandler, boolean perRecord) {
      Multimap partitions = schemaTableClassifier.classify(batch);
      Iterator var7 = partitions.keySet().iterator();

      while(var7.hasNext()) {
         SchemaAndTable key = (SchemaAndTable)var7.next();
         Iterator recordIterator = partitions.get(key).iterator();
         this.write((Iterator)recordIterator, (Object)key, recordWriters, errorRecordHandler, perRecord);
      }

   }

   public void write(Batch batch, ELEval tableNameEval, ELVars tableNameVars, String tableNameTemplate, LoadingCache recordWriters, ErrorRecordHandler errorRecordHandler, boolean perRecord) {
      Multimap partitions = ELUtils.partitionBatchByExpression(tableNameEval, tableNameVars, tableNameTemplate, batch);
      Iterator var9 = partitions.keySet().iterator();

      while(var9.hasNext()) {
         String tableName = (String)var9.next();
         Iterator recordIterator = partitions.get(tableName).iterator();
         this.write((Iterator)recordIterator, (Object)tableName, recordWriters, errorRecordHandler, perRecord);
      }

   }

   public void write(Iterator recordIterator, Object key, LoadingCache recordWriters, ErrorRecordHandler errorRecordHandler, boolean perRecord) {
      JdbcRecordWriter jdbcRecordWriter;
      try {
         jdbcRecordWriter = (JdbcRecordWriter)recordWriters.getUnchecked(key);
      } catch (UncheckedExecutionException var12) {
         Throwable throwable = var12.getCause();
         Object errorCode;
         Object[] messageParams;
         if (throwable instanceof StageException) {
            StageException stageEx = (StageException)var12.getCause();
            errorCode = stageEx.getErrorCode();
            messageParams = stageEx.getParams();
         } else {
            errorCode = JdbcErrors.JDBC_301;
            messageParams = new Object[]{var12.getMessage(), var12.getCause()};
         }

         while(recordIterator.hasNext()) {
            Record record = (Record)recordIterator.next();
            errorRecordHandler.onError(new OnRecordErrorException(record, (ErrorCode)errorCode, messageParams));
         }

         return;
      }

      List errors = perRecord ? jdbcRecordWriter.writePerRecord(recordIterator) : jdbcRecordWriter.writeBatch(recordIterator);
      Iterator var14 = errors.iterator();

      while(var14.hasNext()) {
         OnRecordErrorException error = (OnRecordErrorException)var14.next();
         errorRecordHandler.onError(error);
      }

   }

   public boolean isSqlTypeOneOf(int actualSqlType, int... sqlTypes) {
      int[] var3 = sqlTypes;
      int var4 = sqlTypes.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         int sqlType = var3[var5];
         if (sqlType == actualSqlType) {
            return true;
         }
      }

      return false;
   }

   public String generateQuery(int opCode, String tableName, List primaryKeys, List primaryKeyParams, Map columns, int numRecords, boolean caseSensitive, boolean multiRow, Record record, boolean includeReturningOnInsert) throws OnRecordErrorException {
      if (opCode != 1 && primaryKeys.isEmpty() || opCode == 2 && primaryKeyParams.isEmpty()) {
         LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_60, new Object[]{primaryKeys}));
         throw new OnRecordErrorException(record, JdbcErrors.JDBC_60, new Object[]{primaryKeys});
      } else {
         String query;
         String valuePlaceholder;
         String valuePlaceholders;
         String returningStatement;
         if (!caseSensitive) {
            switch (opCode) {
               case 1:
                  valuePlaceholder = String.format("(%s)", joiner.join(columns.values()));
                  valuePlaceholders = StringUtils.repeat(valuePlaceholder, ", ", numRecords);
                  returningStatement = includeReturningOnInsert && !primaryKeys.isEmpty() ? String.format(" RETURNING %s", String.join(",", primaryKeys)) : "";
                  query = String.format("INSERT INTO %s (%s) VALUES %s%s", tableName, joiner.join(columns.keySet()), valuePlaceholders, returningStatement);
                  break;
               case 2:
                  valuePlaceholder = String.format("(%s)", joiner.join(primaryKeyParams));
                  valuePlaceholders = StringUtils.repeat(valuePlaceholder, ", ", numRecords);
                  if (multiRow) {
                     query = String.format("DELETE FROM %s WHERE (%s) IN (%s)", tableName, joiner.join(primaryKeys), valuePlaceholders);
                  } else {
                     query = String.format("DELETE FROM %s WHERE %s = ?", tableName, joinerWhereClause.join(primaryKeys));
                  }
                  break;
               case 3:
                  query = String.format("UPDATE %s SET %s = ? WHERE %s = ?", tableName, joinerColumn.join(columns.keySet()), joinerWhereClause.join(primaryKeys));
                  break;
               default:
                  LOG.error("Unsupported Operation code: {}}", opCode);
                  throw new OnRecordErrorException(record, JdbcErrors.JDBC_70, new Object[]{opCode});
            }
         } else {
            switch (opCode) {
               case 1:
                  valuePlaceholder = String.format("(%s)", joiner.join(columns.values()));
                  valuePlaceholders = StringUtils.repeat(valuePlaceholder, ", ", numRecords);
                  returningStatement = includeReturningOnInsert && !primaryKeys.isEmpty() ? String.format(" RETURNING \"%s\"", joinerWithQuote.join(primaryKeys)) : "";
                  query = String.format("INSERT INTO %s (\"%s\") VALUES %s%s", tableName, joinerWithQuote.join(columns.keySet()), valuePlaceholders, returningStatement);
                  break;
               case 2:
                  valuePlaceholder = String.format("(%s)", joiner.join(primaryKeyParams));
                  valuePlaceholders = StringUtils.repeat(valuePlaceholder, ", ", numRecords);
                  if (multiRow) {
                     query = String.format("DELETE FROM %s WHERE (\"%s\") IN (%s)", tableName, joinerWithQuote.join(primaryKeys), valuePlaceholders);
                  } else {
                     query = String.format("DELETE FROM %s WHERE \"%s\" = ?", tableName, joinerWhereClauseWithQuote.join(primaryKeys));
                  }
                  break;
               case 3:
                  query = String.format("UPDATE %s SET \"%s\" = ? WHERE \"%s\" = ?", tableName, joinerColumnWithQuote.join(columns.keySet()), joinerWhereClauseWithQuote.join(primaryKeys));
                  break;
               default:
                  LOG.error("Unsupported Operation code: {}}", opCode);
                  throw new OnRecordErrorException(record, JdbcErrors.JDBC_70, new Object[]{opCode});
            }
         }

         return query;
      }
   }

   public String generateOracleQuery(int opCode, String tableName, List primaryKeys, List primaryKeyParams, Map columns, int numRecords, boolean caseSensitive, Record record) throws OnRecordErrorException {
      if ((opCode == 1 || !primaryKeys.isEmpty()) && (opCode != 2 || !primaryKeyParams.isEmpty())) {
         String query;
         String valuePlaceholder;
         String valuePlaceholders;
         int i;
         if (caseSensitive) {
            switch (opCode) {
               case 1:
                  valuePlaceholder = String.format("(%s)", joiner.join(columns.values()));
                  query = "INSERT ALL ";

                  for(i = 0; i < numRecords; ++i) {
                     query = query + String.format("INTO %s (\"%s\") VALUES %s ", tableName, joinerWithQuote.join(columns.keySet()), valuePlaceholder);
                  }

                  query = query + "SELECT * FROM DUAL";
                  break;
               case 2:
                  valuePlaceholder = String.format("(%s)", joiner.join(primaryKeyParams));
                  valuePlaceholders = StringUtils.repeat(valuePlaceholder, ", ", numRecords);
                  query = String.format("DELETE FROM %s WHERE (\"%s\") IN (%s)", tableName, joinerWithQuote.join(primaryKeys), valuePlaceholders);
                  break;
               case 3:
                  query = String.format("UPDATE %s SET \"%s\" = ? WHERE \"%s\" = ?", tableName, joinerColumnWithQuote.join(columns.keySet()), joinerWhereClauseWithQuote.join(primaryKeys));
                  break;
               case 4:
               case 5:
               case 6:
               case 7:
               default:
                  LOG.error("Unsupported Operation code: {}}", opCode);
                  throw new OnRecordErrorException(record, JdbcErrors.JDBC_70, new Object[]{opCode});
               case 8:
                  query = this.getOracleMergeQuery(tableName, primaryKeys, columns.keySet(), caseSensitive);
            }
         } else {
            switch (opCode) {
               case 1:
                  valuePlaceholder = String.format("(%s)", joiner.join(columns.values()));
                  query = "INSERT ALL ";

                  for(i = 0; i < numRecords; ++i) {
                     query = query + String.format("INTO %s (%s) VALUES %s ", tableName, joiner.join(columns.keySet()), valuePlaceholder);
                  }

                  query = query + "SELECT * FROM DUAL";
                  break;
               case 2:
                  valuePlaceholder = String.format("(%s)", joiner.join(primaryKeyParams));
                  valuePlaceholders = StringUtils.repeat(valuePlaceholder, ", ", numRecords);
                  query = String.format("DELETE FROM %s WHERE (%s) IN (%s)", tableName, joiner.join(primaryKeys), valuePlaceholders);
                  break;
               case 3:
                  query = String.format("UPDATE %s SET %s = ? WHERE %s = ?", tableName, joinerColumn.join(columns.keySet()), joinerWhereClause.join(primaryKeys));
                  break;
               case 4:
               case 5:
               case 6:
               case 7:
               default:
                  LOG.error("Unsupported Operation code: {}}", opCode);
                  throw new OnRecordErrorException(record, JdbcErrors.JDBC_70, new Object[]{opCode});
               case 8:
                  query = this.getOracleMergeQuery(tableName, primaryKeys, columns.keySet(), caseSensitive);
            }
         }

         return query;
      } else {
         LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_60, new Object[]{primaryKeys}));
         throw new OnRecordErrorException(record, JdbcErrors.JDBC_60, new Object[]{primaryKeys});
      }
   }

   private String getOracleMergeQuery(String tableName, List primaryKeys, Set columns, boolean caseSensitive) {
      String usingClause;
      String onClause;
      String updateClause;
      String insertColumns;
      String insertValues;
      if (caseSensitive) {
         usingClause = String.format("\"%s\"", joinerUsingMergeClauseWithQuote.join(columns));
         onClause = joinerOnMergeClause.join((Iterable)primaryKeys.stream().map((pk) -> {
            return String.format("%s.\"%s\" = %s.\"%s\"", transientDestTableName, pk, transientOriginTableName, pk);
         }).collect(Collectors.toList()));
         updateClause = joiner.join((Iterable)columns.stream().filter((col) -> {
            return !primaryKeys.contains(col);
         }).map((col) -> {
            return String.format("%s.\"%s\" = %s.\"%s\"", transientDestTableName, col, transientOriginTableName, col);
         }).collect(Collectors.toList()));
         insertColumns = joiner.join((Iterable)columns.stream().map((col) -> {
            return String.format("%s.\"%s\"", transientDestTableName, col);
         }).collect(Collectors.toList()));
         insertValues = joiner.join((Iterable)columns.stream().map((col) -> {
            return String.format("%s.\"%s\"", transientOriginTableName, col);
         }).collect(Collectors.toList()));
      } else {
         usingClause = String.format("%s", joinerUsingMergeClause.join(columns));
         onClause = joinerOnMergeClause.join((Iterable)primaryKeys.stream().map((pk) -> {
            return String.format("%s.%s = %s.%s", transientDestTableName, pk, transientOriginTableName, pk);
         }).collect(Collectors.toList()));
         updateClause = joiner.join((Iterable)columns.stream().filter((col) -> {
            return !primaryKeys.contains(col);
         }).map((col) -> {
            return String.format("%s.%s = %s.%s", transientDestTableName, col, transientOriginTableName, col);
         }).collect(Collectors.toList()));
         insertColumns = joiner.join((Iterable)columns.stream().map((col) -> {
            return String.format("%s.%s", transientDestTableName, col);
         }).collect(Collectors.toList()));
         insertValues = joiner.join((Iterable)columns.stream().map((col) -> {
            return String.format("%s.%s", transientOriginTableName, col);
         }).collect(Collectors.toList()));
      }

      return String.format("MERGE INTO %s %s USING (SELECT ? AS %s FROM DUAL) %s ON (%s) WHEN MATCHED THEN UPDATE SET %s WHEN NOT MATCHED THEN INSERT (%s) VALUES (%s)", tableName, transientDestTableName, usingClause, transientOriginTableName, onClause, updateClause, insertColumns, insertValues);
   }

   public PreparedStatement getPreparedStatement(List generatedColumnMappings, String query, Connection connection) {
      try {
         PreparedStatement statement;
         if (generatedColumnMappings != null && !generatedColumnMappings.isEmpty()) {
            String[] generatedColumns = new String[generatedColumnMappings.size()];

            for(int i = 0; i < generatedColumnMappings.size(); ++i) {
               generatedColumns[i] = ((JdbcFieldColumnMapping)generatedColumnMappings.get(i)).columnName;
            }

            statement = connection.prepareStatement(query, generatedColumns);
         } else {
            statement = connection.prepareStatement(query);
         }

         return statement;
      } catch (SQLException var8) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var8);
         ErrorCode errorCode = this.errorCodeRetriever.getErrorCodeFromException(var8);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var8, new Object[]{errorInformation}));
         throw new StageException(errorCode, new Object[]{errorInformation, var8});
      }
   }

   public String logError(SQLException e) {
      String errorInfomration = ErrorInformationRetriever.retrieveErrorCause(e);
      LOG.error(errorInfomration, e);
      return errorInfomration;
   }

   public void generateNoMoreDataEvent(PushSource.Context context) {
      LOG.info("No More data to process, Triggered No More Data Event");
      BatchContext batchContext = context.startBatch();
      NoMoreDataEvent.EVENT_CREATOR.create(context, batchContext).createAndSend();
      context.processBatch(batchContext);
   }

   public boolean isElString(String value) {
      return value != null && value.startsWith("${");
   }

   public boolean isPlainString(String value) {
      return value != null && !value.contains("${");
   }

   public void logDatabaseAndDriverInfo(ConnectionManager connectionManager) throws SQLException {
      DatabaseMetaData databaseMetaData = connectionManager.getConnection().getMetaData();
      LOG.info("Database Product name: {}", databaseMetaData.getDatabaseProductName());
      LOG.info("Database product version: {}", databaseMetaData.getDatabaseProductVersion());
      LOG.info("Driver name: {}", databaseMetaData.getDriverName());
      LOG.info("Driver version: {}", databaseMetaData.getDriverVersion());
   }

   public void setTableConstraintsToSchemaWriter(Record record, HikariPoolConfigBean hikariConfigBean, JdbcSchemaWriter schemaWriter, boolean queryOriginTable) {
      List primaryKeys = null;
      String recordTableName = record.getHeader().getAttribute("jdbc.tables");
      if (queryOriginTable) {
         try {
            Connection connection = DriverManager.getConnection(hikariConfigBean.getConnectionString(), hikariConfigBean.getUsername().get(), hikariConfigBean.getPassword().get());

            try {
               this.generateNullableColumnsInformation(connection, schemaWriter, null, recordTableName);

               try {
                  primaryKeys = this.getPrimaryKeys(connection, null, recordTableName);
               } catch (StageException var13) {
                  LOG.warn("Could not retrieve information about the primary keys of the table '{}' by querying the database. The table will be created without primary keys.", recordTableName);
               }
            } catch (Throwable var14) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var12) {
                     var14.addSuppressed(var12);
                  }
               }

               throw var14;
            }

            if (connection != null) {
               connection.close();
            }
         } catch (SQLException var15) {
            LOG.warn("Could not retrieve the information about the column constrains for table '{}' by querying the database. The table will be created without the columns constraints.", recordTableName);
         }
      } else {
         String pkSpecification = record.getHeader().getAttribute(CommonDatabaseHeader.PRIMARY_KEY_SPECIFICATION.get());
         if (pkSpecification != null) {
            try {
               ObjectMapper recordSchema = new ObjectMapper();
               Map primaryKeysInformation = (Map)recordSchema.readValue(pkSpecification, Map.class);
               primaryKeys = new ArrayList();
               Iterator var10 = primaryKeysInformation.keySet().iterator();

               while(var10.hasNext()) {
                  String pk = (String)var10.next();
                  ((List)primaryKeys).add(pk);
               }
            } catch (JsonProcessingException var16) {
               LOG.warn("Could not parse the record headers containing the primary keys of the table '{}'. The table will be created without primary keys.", recordTableName);
            }
         } else {
            LOG.warn("The record headers do not contain the information regarding the primary keys of the table '{}'. The table will be created without primary keys.", recordTableName);
         }
      }

      if (primaryKeys != null) {
         Map constraints = schemaWriter.getConstraints();
         Iterator var19 = ((List)primaryKeys).iterator();

         while(var19.hasNext()) {
            String primaryKey = (String)var19.next();
            if (constraints.containsKey(primaryKey)) {
               ((ColumnDescription)constraints.get(primaryKey)).setPrimaryKey(true);
            } else {
               constraints.put(primaryKey, new ColumnDescription(null, true, false));
            }
         }
      }

   }

   private void generateNullableColumnsInformation(Connection connection, JdbcSchemaWriter schemaWriter, String recordSchema, String tableName) {
      try {
         ResultSet columnMetadata = this.getColumnMetadata(connection, recordSchema, tableName);

         while(columnMetadata.next()) {
            schemaWriter.getConstraints().put(columnMetadata.getString(JdbcDatabaseMetaDataColumn.COLUMN_NAME.getLabel()), new ColumnDescription(!columnMetadata.getString(JdbcDatabaseMetaDataColumn.IS_NULLABLE.getLabel()).equalsIgnoreCase(JdbcDatabaseMetaDataColumnIsNullableValue.NO.getValue())));
         }
      } catch (SQLException var6) {
         LOG.warn("Could not retrieve information about the nullable condition of the columns for table '{}'.", tableName);
      }

   }

   public static boolean checkIfFirstOffsetExceedsSecond(String str1, String str2, int type) {
      String str1withoutNanos = str1.replace("<n>", "");
      String str2withoutNanos = str2.replace("<n>", "");
      if (0 == type) {
         return false;
      } else if (!STRING_TYPES.contains(type) && str1withoutNanos.matches("^-?\\d+(\\.\\d+)?$") && str2withoutNanos.matches("^-?\\d+(\\.\\d+)?$")) {
         return compareNumbers(str1withoutNanos, str2withoutNanos) > 0;
      } else {
         return str1withoutNanos.compareTo(str2withoutNanos) > 0;
      }
   }

   public static int compareNumbers(String num1, String num2) {
      BigDecimal bd1 = new BigDecimal(num1);
      BigDecimal bd2 = new BigDecimal(num2);
      return bd1.compareTo(bd2);
   }

   public static String getDatabaseNameFromCxnString(String connectionString) {
      String[] parts = connectionString.split(":", 3);
      if (parts.length > 2) {
         String subname = parts[2];
         if (subname.startsWith("//")) {
            parts = subname.split("/");
            if (parts.length == 4) {
               return parts[3];
            }
         }
      }

      return "";
   }

   static {
      STRING_TYPES.add(1);
      STRING_TYPES.add(12);
      STRING_TYPES.add(-1);
      STRING_TYPES.add(2005);
      STRING_TYPES.add(2009);
      STRING_TYPES.add(-15);
      STRING_TYPES.add(-9);
      STRING_TYPES.add(-16);
      STRING_TYPES.add(2011);
      STRING_TYPES.add(1111);
      STRING_TYPES.add(2000);
      STRING_TYPES.add(2001);
      STRING_TYPES.add(2002);
      STRING_TYPES.add(2003);
      STRING_TYPES.add(2006);
      STRING_TYPES.add(70);
      STRING_TYPES.add(2012);
      STANDARD_DATA_ERROR_SQLSTATES = ImmutableMap.of("21", "Cardinality violation", "22", "Data exception", "23", "Constraint violation", "42", "Syntax error or access rule violation", "44", "WITH CHECK OPTION violation");
      ORACLE_DATA_SQLSTATES = ImmutableSet.of("72000");
      MYSQL_DATA_ERROR_ERROR_CODES = ImmutableMap.of("1364", "Field '%s' doesn't have a default value", "1366", "Incorrect %s value: '%s' for column '%s' at row %ld", "1391", "Key part '%s' length cannot be 0");
      String generatedString = (new RandomStringGenerator.Builder()).withinRange(97, 122).build().generate(10);
      transientTableName = generatedString;
      transientDestTableName = generatedString + "_mergetemp_dest";
      transientOriginTableName = generatedString + "_mergetemp_origin";
   }
}
