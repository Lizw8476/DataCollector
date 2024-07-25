package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.SQLParseException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.DatabaseOperation;
import java.math.BigDecimal;
import java.util.Optional;
import org.parboiled.Node;
import org.parboiled.support.ParseTreeUtils;

public class SQLParserVisitorLarge extends SQLParserVisitor {
   public SQLParserResponse visit(SQLParserRequest request, SQLParserResponse response) throws SQLParseException {
      super.visit(request, response);
      TableColumn column;
      switch (request.getOperation()) {
         case LOB_WRITE:
            column = this.findColumn(request);
            this.processLobWrite(request, response, column);
            break;
         case LOB_ERASE:
            column = this.findColumn(request);
            this.processLobErase(request, response, column);
            break;
         case LOB_TRIM:
            column = this.findColumn(request);
            this.processLobTrim(request, response, column);
      }

      return response;
   }

   private TableColumn findColumn(SQLParserRequest request) {
      BigDecimal object = request.getObject();
      TableColumn column = request.getTable().seekLobColumn(object);
      if (column == null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1198, new Object[]{object, request.getTable().getName()});
      } else {
         return column;
      }
   }

   private void processLobWrite(SQLParserRequest request, SQLParserResponse response, TableColumn column) {
      Node lobNode = ParseTreeUtils.findNode(response.getResult().parseTreeRoot, (input) -> {
         return input.getLabel().equals(SQLParserRule.BLOB_CONTENT.rule);
      });
      if (lobNode == null) {
         lobNode = ParseTreeUtils.findNode(response.getResult().parseTreeRoot, (input) -> {
            return input.getLabel().equals(SQLParserRule.CLOB_CONTENT.rule);
         });
      }

      if (lobNode != null) {
         String lobText = request.getStatement().substring(lobNode.getStartIndex(), lobNode.getEndIndex());
         response.getNewValuesReal().put(column.getName(), Optional.of(lobText));
      }

      response.getLobHeaders().setOperation(DatabaseOperation.LOB_WRITE.name);
      response.getLobHeaders().setColumn(column.getName());
   }

   private void processLobErase(SQLParserRequest request, SQLParserResponse response, TableColumn column) {
      Node lobELen = ParseTreeUtils.findNode(response.getResult().parseTreeRoot, (input) -> {
         return input.getLabel().equals(SQLParserRule.LOB_E_LEN.rule);
      });
      Node lobOffset = ParseTreeUtils.findNode(response.getResult().parseTreeRoot, (input) -> {
         return input.getLabel().equals(SQLParserRule.LOB_OFFSET.rule);
      });
      if (lobELen != null && lobOffset != null) {
         String eLen = request.getStatement().substring(lobELen.getStartIndex(), lobELen.getEndIndex());
         String offset = request.getStatement().substring(lobOffset.getStartIndex(), lobOffset.getEndIndex());
         response.getLobHeaders().setLength(eLen);
         response.getLobHeaders().setOffset(offset);
      }

      response.getLobHeaders().setOperation(DatabaseOperation.LOB_ERASE.name);
      response.getLobHeaders().setColumn(column.getName());
   }

   private void processLobTrim(SQLParserRequest request, SQLParserResponse response, TableColumn column) {
      Node lobLen = ParseTreeUtils.findNode(response.getResult().parseTreeRoot, (input) -> {
         return input.getLabel().equals(SQLParserRule.LOB_E_LEN.rule);
      });
      if (lobLen != null) {
         String len = request.getStatement().substring(lobLen.getStartIndex(), lobLen.getEndIndex());
         response.getLobHeaders().setLength(len);
      }

      response.getLobHeaders().setOperation(DatabaseOperation.LOB_TRIM.name);
      response.getLobHeaders().setColumn(column.getName());
   }
}
