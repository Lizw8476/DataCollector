package com.streamsets.pipeline.lib.jdbc.parser.sql;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.jdbc.OracleCDCOperation;
import java.nio.charset.StandardCharsets;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;
import org.antlr.v4.runtime.ANTLRInputStream;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.ParserRuleContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import plsql.plsqlLexer;
import plsql.plsqlParser;

public final class ParseUtil {
   private static final int TIMESTAMP_TZ_TYPE = -101;
   private static final int TIMESTAMP_LTZ_TYPE = -102;
   public static final String EMPTY_STRING = "";
   public static final String NULL_VALUE = null;
   public static final Map JDBCTypeNames = new HashMap();
   private static final Logger LOG = LoggerFactory.getLogger(ParseUtil.class);

   private ParseUtil() {
   }

   public static ParserRuleContext getParserRuleContext(String queryString, int op) throws UnparseableSQLException {
      return getParserRuleContext(queryString, op, false);
   }

   public static ParserRuleContext getParserRuleContext(String queryString, int op, boolean lobsEnabled) throws UnparseableSQLException {
      plsqlLexer lexer = new plsqlLexer(new ANTLRInputStream(queryString));
      CommonTokenStream tokenStream = new CommonTokenStream(lexer);
      plsqlParser parser = new plsqlParser(tokenStream);
      parser.removeErrorListeners();
      parser.addErrorListener(new SqlParserErrorListener());
      ParserRuleContext context = null;
      switch (OracleCDCOperation.fromOpCode(op)) {
         case UPDATE:
         case SELECT_FOR_UPDATE:
            context = parser.update_statement();
            break;
         case INSERT:
            context = parser.insert_statement();
            break;
         case DELETE:
            context = parser.delete_statement();
            break;
         case LOB_WRITE:
         case LOB_TRIM:
         case LOB_ERASE:
            if (lobsEnabled) {
               context = parser.block();
            }
         case DDL:
         case COMMIT:
         case ROLLBACK:
         case UNSUPPORTED:
            break;
         default:
            throw new UnparseableSQLException(queryString);
      }

      return (ParserRuleContext)context;
   }

   public static int getOperation(int op) {
      return getOperation(op, false);
   }

   public static int getOperation(int op, boolean lobsEnabled) {
      switch (OracleCDCOperation.fromOpCode(op)) {
         case UPDATE:
         case SELECT_FOR_UPDATE:
            return 3;
         case INSERT:
            return 1;
         case DELETE:
            return 2;
         case LOB_WRITE:
         case LOB_TRIM:
         case LOB_ERASE:
            if (lobsEnabled) {
               return 3;
            }
         case DDL:
         case COMMIT:
         case ROLLBACK:
         default:
            return -1;
      }
   }

   public static String giveActualValue(boolean isEmptyStringEqualsNull, String value) {
      return isEmptyStringEqualsNull && value != null && value.equals("") ? NULL_VALUE : value;
   }

   public static String removeQuotesFromColumnName(String quotedString) {
      return quotedString.replace("\"", "");
   }

   public static Field generateFieldForSource(boolean isEmptyStringEqualsNull, String column, String columnValue, int columnType, DateTimeColumnHandler dateTimeColumnHandler, ParseUtilParameters lobParams) throws StageException {
      return generateField(column, giveActualValue(isEmptyStringEqualsNull, columnValue), columnType, dateTimeColumnHandler, lobParams);
   }

   public static Field generateField(String column, String columnValue, int columnType, DateTimeColumnHandler dateTimeColumnHandler) throws StageException {
      return generateField(column, columnValue, columnType, dateTimeColumnHandler, new ParseUtilParameters());
   }

   public static Field generateField(boolean isEmptyStringEqualsNull, String column, String columnValue, int columnType, DateTimeColumnHandler dateTimeColumnHandler) throws StageException {
      return generateField(column, giveActualValue(isEmptyStringEqualsNull, columnValue), columnType, dateTimeColumnHandler);
   }

   public static Field generateField(String column, String columnValue, int columnType, DateTimeColumnHandler dateTimeColumnHandler, ParseUtilParameters lobParams) throws StageException {
      Field field;
      switch (columnType) {
         case -102:
            field = dateTimeColumnHandler.getTimestampWithLocalTimezone(columnValue);
            break;
         case -101:
         case 2014:
            field = dateTimeColumnHandler.getTimestampWithTimezoneField(columnValue);
            break;
         case -16:
         case -15:
         case -9:
         case -1:
         case 1:
         case 12:
            field = Field.create(Type.STRING, columnValue);
            break;
         case -8:
         case 0:
         case 70:
         case 1111:
         case 2000:
         case 2001:
         case 2002:
         case 2003:
         case 2006:
         case 2009:
         case 2011:
         case 2012:
         case 2013:
         default:
            throw new UnsupportedFieldTypeException(column, columnValue, columnType);
         case -7:
         case 16:
            field = Field.create(Type.BOOLEAN, columnValue);
            break;
         case -6:
         case 5:
            field = Field.create(Type.SHORT, columnValue);
            break;
         case -5:
            field = Field.create(Type.LONG, columnValue);
            break;
         case -4:
         case -3:
         case -2:
            field = Field.create(Type.BYTE_ARRAY, RawTypeHandler.parseRaw(column, columnValue, columnType));
            break;
         case 2:
         case 3:
            field = Field.create(Type.DECIMAL, columnValue);
            break;
         case 4:
            field = Field.create(Type.INTEGER, columnValue);
            break;
         case 6:
         case 7:
            field = Field.create(Type.FLOAT, columnValue);
            break;
         case 8:
            field = Field.create(Type.DOUBLE, columnValue);
            break;
         case 91:
         case 92:
         case 93:
            field = dateTimeColumnHandler.getDateTimeStampField(column, columnValue, columnType);
            break;
         case 2005:
            if (lobParams.lobsEnabled) {
               if (lobParams.maxLobSize > 0 && columnValue.length() > lobParams.maxLobSize) {
                  field = Field.create(Type.STRING, null);
               } else {
                  field = Field.create(Type.STRING, columnValue);
               }
               break;
            } else if (lobParams.callerIsSource) {
               field = null;
               break;
            }
         case 2004:
            if (lobParams.lobsEnabled) {
               field = parseBLOB(column, columnValue, columnType, lobParams.maxLobSize);
            } else {
               if (!lobParams.callerIsSource) {
                  throw new UnsupportedFieldTypeException(column, columnValue, columnType);
               }

               field = null;
            }
      }

      return field;
   }

   private static Field parseBLOB(String column, String columnValue, int columnType, int maxLobSize) {
      Field field = null;
      if (columnValue == null) {
         return Field.create(Type.BYTE_ARRAY, columnValue);
      } else {
         byte[] value;
         if (columnValue.equals(LobType.BLOB.getEmptyValue())) {
            value = columnValue.getBytes(StandardCharsets.UTF_8);
         } else {
            value = RawTypeHandler.parseRaw(column, columnValue, columnType);
         }

         if (maxLobSize > 0 && value.length > maxLobSize) {
            field = null;
         } else {
            field = Field.create(Type.BYTE_ARRAY, value);
         }

         return field;
      }
   }

   static {
      java.lang.reflect.Field[] var0 = Types.class.getFields();
      int var1 = var0.length;

      for(int var2 = 0; var2 < var1; ++var2) {
         java.lang.reflect.Field jdbcType = var0[var2];

         try {
            JDBCTypeNames.put((Integer)jdbcType.get(null), jdbcType.getName());
         } catch (Exception var5) {
            LOG.warn("JDBC Type Name access error", var5);
         }
      }

   }
}
