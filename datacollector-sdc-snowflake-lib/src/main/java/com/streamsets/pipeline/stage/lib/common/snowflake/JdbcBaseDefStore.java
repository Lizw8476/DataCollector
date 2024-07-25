package com.streamsets.pipeline.stage.lib.common.snowflake;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.destination.snowflake.definitions.ColumnDefImpl;
import com.streamsets.pipeline.stage.destination.snowflake.definitions.ColumnResult;
import com.streamsets.pipeline.stage.destination.snowflake.definitions.SnowflakeColumnType;
import com.streamsets.pipeline.stage.destination.snowflake.definitions.TableDefImpl;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.ColumnType;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.utils.DataSourceOperator;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class JdbcBaseDefStore implements TableDefStore {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcBaseDefStore.class);
   protected final DataSourceOperator dataSourceOperator;
   protected final String database;
   protected final String schema;
   protected final boolean upperCaseSchema;
   protected final boolean autoCreate;

   JdbcBaseDefStore(DataSourceOperator dataSourceOperator, String database, String schema, boolean autoCreate, boolean upperCaseSchema) {
      this.dataSourceOperator = dataSourceOperator;
      this.database = SqlSchemaUtils.getEntityName(database, upperCaseSchema);
      this.schema = SqlSchemaUtils.getEntityName(schema, upperCaseSchema);
      this.upperCaseSchema = upperCaseSchema;
      this.autoCreate = autoCreate;
   }

   public String getDatabase() {
      return this.database;
   }

   public String getSchema() {
      return this.schema;
   }

   protected abstract String getDescDdl(String var1, String var2, String var3);

   public TableDef get(String table) throws StageException {
      String tableEntity = SqlSchemaUtils.getEntityName(table, this.upperCaseSchema);

      try {
         List columns = new ArrayList();
         List primaryKeyColumns = new ArrayList();
         ResultSet resultSet = this.dataSourceOperator.query(this.getDescDdl(this.getDatabase(), this.getSchema(), tableEntity)).retry(false).executeWithResultSet();

         try {
            while(resultSet.next()) {
               String type = resultSet.getString(ColumnResult.TYPE.get());
               ColumnDef column = (new ColumnDefImpl()).setName(resultSet.getString(ColumnResult.NAME.get())).setTypeAsString(type);
               String typeName = type.split("\\(")[0];
               if (SnowflakeColumnType.VARCHAR.name().equals(typeName)) {
                  String length = StringUtils.substringBetween(type, "(", ")");
                  if (length != null && Integer.parseInt(length) == 1) {
                     typeName = SnowflakeColumnType.CHAR.name();
                  }
               }

               ColumnType columnType = SnowflakeColumnType.parse(typeName);
               if (columnType == null) {
                  LOG.error(ErrorLogFormatter.formatError(Errors.SNOWFLAKE_14, new Object[]{column.getName(), tableEntity, typeName}));
                  throw new StageException(Errors.SNOWFLAKE_14, new Object[]{column.getName(), tableEntity, typeName});
               }

               column.setType(columnType);
               columns.add(column);
               if (resultSet.getString(ColumnResult.IS_PRIMARY_KEY.get()).equals("Y")) {
                  primaryKeyColumns.add(column.getName());
               }
            }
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

         return (new TableDefImpl()).setDatabase(this.getDatabase()).setSchema(this.getSchema()).setName(tableEntity).setUpperCaseSchema(this.upperCaseSchema).setColumns(columns).setPrimaryKeyColumns(primaryKeyColumns).setExists(!columns.isEmpty());
      } catch (SQLException var12) {
         if (var12.getErrorCode() == 2003 && this.autoCreate) {
            return (new TableDefImpl()).setDatabase(this.getDatabase()).setSchema(this.getSchema()).setName(tableEntity).setUpperCaseSchema(this.upperCaseSchema).setColumns(Collections.emptyList()).setPrimaryKeyColumns(Collections.emptyList()).setExists(false);
         } else {
            String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var12);
            LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_90, var12, new Object[]{table, errorInformation}));
            throw new StageException(Errors.SNOWFLAKE_90, new Object[]{table, errorInformation, var12});
         }
      }
   }
}
