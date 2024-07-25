package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement.SelectLargeObjectColumnObjectId;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.LogMinerContentGroup;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.TableObjectColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.LogMinerHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleDataType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleDictionaryOperationType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr.PlSqlGrammarReport;
import java.math.BigDecimal;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;

public class DictionaryMinerLarge extends DictionaryMiner {
   public DictionaryMinerLarge(OracleCDCOriginRealm realm, LogMinerHandler handler) {
      super(realm, handler);
   }

   protected void registerColumn(TableObjectColumn column) {
      super.registerColumn(column);
      this.registerLobColumn(column);
   }

   public void registerTableChange(LogMinerContentGroup record, PlSqlGrammarReport report) {
      super.registerTableChange(record, report);
      TableObject tableObject = report.tableOperation == OracleDictionaryOperationType.ALTER_TABLE ? report.targetTable : report.sourceTable;
      Iterator var4 = tableObject.getColumns().entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry column = (Map.Entry)var4.next();
         this.registerLobColumn(new TableObjectColumn(tableObject, (TableColumn)column.getValue()));
      }

   }

   private void registerLobColumn(TableObjectColumn column) {
      Optional type = OracleDataType.type(column.getColumn().getType());
      if (type.isPresent()) {
         switch ((OracleDataType)type.get()) {
            case BLOB:
            case CLOB:
               SelectLargeObjectColumnObjectId statementExecutor = new SelectLargeObjectColumnObjectId(this.getRealm(), SessionScope.LARGE_OBJECT, column.getColumn().getName(), column.getTable().getObject());

               try {
                  BigDecimal object = statementExecutor.find();
                  column.getColumn().setObject(object);
                  break;
               } catch (Exception var5) {
                  throw new StageException(OracleCDCOriginError.ORACLE_CDC_1200, new Object[]{column.getColumn().getName(), column.getTable().getName(), var5});
               }
            case LONG:
            case RAW:
            case LONG_RAW:
            case BFILE:
               LogVault.warn("Attempted to register column of unsupported large type {} in column {} of table {} and schema {}", column.getColumn().getType(), column.getColumn().getName(), column.getTable().getName(), column.getTable().getSchema());
         }

      }
   }
}
