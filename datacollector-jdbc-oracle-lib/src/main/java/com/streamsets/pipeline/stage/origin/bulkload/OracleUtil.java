package com.streamsets.pipeline.stage.origin.bulkload;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.DataType;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.SchemaAndTable;
import com.streamsets.pipeline.lib.jdbc.UnknownTypeAction;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OracleUtil extends JdbcUtil {
   private static final Logger LOG = LoggerFactory.getLogger(OracleUtil.class);
   private static final String[] METADATA_TABLE_TYPE = new String[]{"TABLE"};

   LinkedHashMap resultSetToFields(ResultSet rs, ErrorRecordHandler errorRecordHandler) {
      LinkedHashMap fields = null;

      try {
         ResultSetMetaData md = rs.getMetaData();
         fields = new LinkedHashMap(md.getColumnCount());

         for(int i = 1; i <= md.getColumnCount(); ++i) {
            String columnName = md.getColumnName(i);
            Object value = rs.getObject(i);
            int columnType = md.getColumnType(i);

            String errorInformation;
            try {
               Field field = this.resultToField(md, rs, i, 1000, 1000, DataType.USE_COLUMN_TYPE, UnknownTypeAction.CONVERT_TO_STRING, false, DatabaseVendor.ORACLE);
               fields.put(md.getColumnLabel(i), field);
            } catch (SQLException var11) {
               errorInformation = ErrorInformationRetriever.retrieveErrorCause(var11);
               LOG.error(ErrorLogFormatter.formatException(Errors.ORACLE_11, var11, new Object[]{columnName, columnType, value, errorInformation}));
               errorRecordHandler.onError(Errors.ORACLE_11, new Object[]{columnName, columnType, value, errorInformation, var11});
            } catch (IOException var12) {
               errorInformation = ErrorInformationRetriever.retrieveErrorCause(var12);
               LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_03, var12, new Object[]{columnName, columnType, value, errorInformation}));
               errorRecordHandler.onError(JdbcErrors.JDBC_03, new Object[]{columnName, columnType, value, errorInformation});
            }
         }
      } catch (SQLException var13) {
         LOG.error(ErrorLogFormatter.formatException(Errors.ORACLE_18, var13, new Object[]{ErrorInformationRetriever.retrieveErrorCause(var13)}));
         errorRecordHandler.onError(Errors.ORACLE_18, new Object[]{ErrorInformationRetriever.retrieveErrorCause(var13), var13});
      }

      return fields;
   }

   static String getNextRowID(String actualRowID) {
      char lastCharacter = actualRowID.charAt(actualRowID.length() - 1);
      String genericChars = actualRowID.substring(0, actualRowID.length() - 1);
      return getNextCharacter(genericChars, lastCharacter);
   }

   private static String getNextCharacter(String genericPart, char lastCharacter) {
      String resultChar;
      switch (lastCharacter) {
         case '+':
            resultChar = genericPart + "/";
            break;
         case '/':
            resultChar = getNextCharacter(genericPart.substring(0, genericPart.length() - 1), genericPart.charAt(genericPart.length() - 1)) + "A";
            break;
         case '9':
            resultChar = genericPart + "+";
            break;
         case 'Z':
            resultChar = genericPart + "a";
            break;
         case 'z':
            resultChar = genericPart + "0";
            break;
         default:
            resultChar = genericPart + (char)(lastCharacter + 1);
      }

      return resultChar;
   }

   ResultSet getSchemasAndTablesFromDBMetadata(Connection connection, SchemaAndTable schemaAndTable) throws SQLException {
      return connection.getMetaData().getTables(connection.getCatalog(), schemaAndTable.getSchemaName(), schemaAndTable.getTableName(), METADATA_TABLE_TYPE);
   }
}
