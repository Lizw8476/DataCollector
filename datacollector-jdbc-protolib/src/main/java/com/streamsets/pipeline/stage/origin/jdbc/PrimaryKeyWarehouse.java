package com.streamsets.pipeline.stage.origin.jdbc;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ext.DataCollectorServices;
import com.streamsets.pipeline.api.ext.json.JsonMapper;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.common.ExtendedColumnDescription;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.common.MetadataStatement;
import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PrimaryKeyWarehouse {
   private static final Logger LOG = LoggerFactory.getLogger(PrimaryKeyWarehouse.class);
   public static final JsonMapper MAPPER = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapper");
   private final Connection connection;
   private final JdbcUtil jdbcUtil;
   private final Map<DatabaseTable, PrimaryKeyMetaData> primaryKeysMap = new HashMap();

   public PrimaryKeyWarehouse(Connection connection) {
      this.connection = connection;
      this.jdbcUtil = new JdbcUtil();
   }

   private PrimaryKeyMetaData computePrimaryKeys(DatabaseTable databaseTable) {
      List primaryKeys = this.jdbcUtil.getPrimaryKeys(this.connection, databaseTable.getSchema(), databaseTable.getTable());
      Map tableColumns = new LinkedHashMap();
      String leftQuotingCharacter = databaseTable.getLeftQuotingCharacter();
      String rightQuotingCharacter = databaseTable.getRightQuotingCharacter();
      String table = leftQuotingCharacter + databaseTable.getTable() + rightQuotingCharacter;
      String query;
      if (databaseTable.getSchema().isEmpty()) {
         query = MetadataStatement.SELECT_FROM_TABLE_EMPTY_SCHEMA.get(table);
      } else {
         String schema = leftQuotingCharacter + databaseTable.getSchema() + rightQuotingCharacter;
         query = MetadataStatement.SELECT_FROM_TABLE.get(schema, table);
      }

      try {
         Statement statement = this.connection.createStatement();

         try {
            ResultSet result = statement.executeQuery(query);

            try {
               ResultSetMetaData metadata = result.getMetaData();
               int columns = metadata.getColumnCount();

               for(int i = 1; i <= columns; ++i) {
                  String name = metadata.getColumnName(i);
                  tableColumns.put(name, new ExtendedColumnDescription(metadata.getColumnType(i), metadata.getColumnDisplaySize(i), metadata.getPrecision(i), metadata.getScale(i), metadata.isSigned(i), metadata.isCurrency(i)));
               }
            } catch (Throwable var17) {
               if (result != null) {
                  try {
                     result.close();
                  } catch (Throwable var15) {
                     var17.addSuppressed(var15);
                  }
               }

               throw var17;
            }

            if (result != null) {
               result.close();
            }
         } catch (Throwable var18) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var14) {
                  var18.addSuppressed(var14);
               }
            }

            throw var18;
         }

         if (statement != null) {
            statement.close();
         }
      } catch (SQLException var19) {
         String info = ErrorInformationRetriever.retrieveErrorCause(var19);
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_641, var19, new Object[]{databaseTable, info}));
         throw new StageException(JdbcErrors.JDBC_641, new Object[]{databaseTable, info, var19});
      }

      Map primaryKeyDescription = new LinkedHashMap();
      Iterator var23 = primaryKeys.iterator();

      String info;
      while(var23.hasNext()) {
         info = (String)var23.next();
         primaryKeyDescription.put(info, (ExtendedColumnDescription)tableColumns.get(info));
      }

      try {
         return new PrimaryKeyMetaData(primaryKeyDescription);
      } catch (IOException var16) {
         info = ErrorInformationRetriever.retrieveErrorCause(var16);
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_642, var16, new Object[]{databaseTable, info}));
         throw new StageException(JdbcErrors.JDBC_642, new Object[]{databaseTable, info, var16});
      }
   }

   public PrimaryKeyMetaData getPrimaryKeyMetaData(DatabaseTable databaseTable) {
      return (PrimaryKeyMetaData)this.primaryKeysMap.computeIfAbsent(databaseTable, this::computePrimaryKeys);
   }
}
