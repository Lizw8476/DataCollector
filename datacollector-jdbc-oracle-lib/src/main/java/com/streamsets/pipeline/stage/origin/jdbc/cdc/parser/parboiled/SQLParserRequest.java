package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Complex;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.DatabaseOperation;
import java.math.BigDecimal;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class SQLParserRequest {
   private final SQLParser parser;
   private final DatabaseOperation operation;
   private final TableObject table;
   private final String statement;
   private final BigDecimal object;

   public SQLParserRequest(Complex complex, SQLParser parser) {
      this.parser = parser;
      this.operation = DatabaseOperation.operations[complex.getMessage().getData().getRecord().getRow().getOperationCode()];
      this.table = complex.getMessage().getData().getRecord().getTable();
      this.statement = complex.getMessage().getData().getRecord().getRow().getRedoStatement();
      this.object = complex.getMessage().getData().getRecord().getRow().getDataObject();
   }

   public SQLParser getParser() {
      return this.parser;
   }

   public DatabaseOperation getOperation() {
      return this.operation;
   }

   public TableObject getTable() {
      return this.table;
   }

   public String getStatement() {
      return this.statement;
   }

   public BigDecimal getObject() {
      return this.object;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("parser", this.parser).append("operation", this.operation).append("table", this.table).append("statement", this.statement).append("object", this.object).toString();
   }
}
