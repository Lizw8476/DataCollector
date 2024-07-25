package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.interpreter;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.SQLParseException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Complex;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.ColumnMode;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleColumnType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.PseudoColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled.SQLParser;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled.SQLParserRequest;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled.SQLParserResponse;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled.SQLParserVisitor;
import java.util.Map;
import java.util.function.Supplier;

public class OperationInterpreter implements Supplier {
   private final OracleCDCOriginRealm realm;
   private final SQLParserVisitor visitor;
   private final Complex complex;
   private SQLParserRequest request;
   private SQLParserResponse response;

   public OperationInterpreter(OracleCDCOriginRealm realm, SQLParserVisitor visitor, Complex complex) {
      this.realm = realm;
      this.visitor = visitor;
      this.complex = complex;
   }

   public Complex get() {
      return this.interpret();
   }

   private Complex interpret() {
      switch (this.complex.getMessage().getType()) {
         case RECORD:
         case EVICTION:
            switch (this.complex.getMessage().getData().getRecord().getRow().getOperationCode()) {
               case 5:
                  this.complexDDL();
                  break;
               case 7:
                  this.complexTCL();
                  break;
               default:
                  this.parse();
                  this.decode();
                  this.complexDML();
            }
         case EVENT:
         case NOTICE:
         default:
            return this.complex;
      }
   }

   private void parse() {
      SQLParser parser = (SQLParser)this.realm.getSqlParserVault().get();
      if (LogVault.isTraceEnabled(LogVault.$dmlparser)) {
         LogVault.trace((LogVault)LogVault.$dmlparser, (String)"Thread <{}> using parser <{}>", (Object)Thread.currentThread().getId(), (Object)parser.hashCode());
      }

      this.request = new SQLParserRequest(this.complex, parser);

      try {
         if (this.realm.getConfiguration().data.parseRedo) {
            this.response = this.responseWithParse(this.request);
         } else {
            this.response = this.responseWithoutParse(this.request);
         }

      } catch (SQLParseException var3) {
         throw new StageException(var3.getErrorCode(), var3.getParameters());
      }
   }

   private SQLParserResponse responseWithParse(SQLParserRequest request) throws SQLParseException {
      return this.visitor.visit(request, new SQLParserResponse());
   }

   private SQLParserResponse responseWithoutParse(SQLParserRequest request) throws SQLParseException {
      this.response = new SQLParserResponse();
      this.response.setSchema(this.complex.getMessage().getData().getRecord().getTable().getSchema());
      this.response.setTable(this.complex.getMessage().getData().getRecord().getTable().getName());
      return this.response;
   }

   private void decode() {
      this.decode(ColumnMode.REAL, this.response.getOldValuesReal(), this.response.getOldBagValuesReal());
      this.decode(ColumnMode.REAL, this.response.getNewValuesReal(), this.response.getNewBagValuesReal());
      this.decode(ColumnMode.VIRTUAL, this.response.getOldValuesVirtual(), this.response.getOldBagValuesVirtual());
      this.decode(ColumnMode.VIRTUAL, this.response.getNewValuesVirtual(), this.response.getNewBagValuesVirtual());
   }

   private void decode(ColumnMode mode, Map rawValues, Map bagValues) {
      bagValues.clear();
      rawValues.forEach((column, value) -> {
         TableColumn tableColumn = null;
         switch (mode) {
            case REAL:
               tableColumn = (TableColumn)this.complex.getMessage().getData().getRecord().getTable().getColumnsNames().get(column);
               break;
            case VIRTUAL:
               tableColumn = PseudoColumn.obtainPseudoColumnByName(column).getColumn();
         }

         if (tableColumn.getVariety() != null) {
            bagValues.put(column, OracleColumnType.translate(tableColumn, value, this.realm));
         } else {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1076, new Object[]{this.complex.getMessage().getData().getRecord().getTable().toString(), tableColumn.toString()});
         }
      });
   }

   private Complex complexTCL() {
      this.complex.rosetta();
      return this.complex;
   }

   private Complex complexDDL() {
      this.complex.rosetta();
      return this.complex;
   }

   private Complex complexDML() {
      this.complex.rosetta(this.response);
      return this.complex;
   }
}
