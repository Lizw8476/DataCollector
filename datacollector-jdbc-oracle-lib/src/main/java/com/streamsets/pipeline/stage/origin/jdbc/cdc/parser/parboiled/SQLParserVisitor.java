package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.EmptySQLException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.MissingColumnsException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.NonParseableSQLException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.OperationSQLException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.SQLParseException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.PseudoColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.commons.lang3.StringUtils;
import org.parboiled.Node;
import org.parboiled.Rule;
import org.parboiled.parserunners.BasicParseRunner;
import org.parboiled.parserunners.ParseRunner;
import org.parboiled.support.ParseTreeUtils;

public class SQLParserVisitor {
   private final AtomicLong uuidGenerator = new AtomicLong();

   public SQLParserResponse visit(SQLParserRequest request, SQLParserResponse response) throws SQLParseException {
      this.parseStatement(request, response);
      this.obtainSchema(request, response);
      this.obtainTable(request, response);
      this.obtainValues(request, response);
      this.reorderColumns(request, response);
      return response;
   }

   public void parseStatement(SQLParserRequest request, SQLParserResponse response) throws SQLParseException {
      if (StringUtils.isEmpty(request.getStatement())) {
         throw new EmptySQLException(request.getStatement(), request.getOperation().name);
      } else if (request.getOperation().rule == null) {
         throw new OperationSQLException(request.getStatement(), request.getOperation().name);
      } else {
         long uuid = this.uuidGenerator.incrementAndGet();
         if (LogVault.isTraceEnabled(LogVault.$dmlparser)) {
            LogVault.trace((LogVault)LogVault.$dmlparser, (String)"{} - Going to parse request: {}", (Object)uuid, (Object)request);
         }

         ParseRunner runner = new BasicParseRunner((Rule)request.getOperation().rule.apply(request.getParser()));
         if (LogVault.isTraceEnabled(LogVault.$dmlparser)) {
            LogVault.trace((LogVault)LogVault.$dmlparser, (String)"{} - Parser runner is: {}", (Object)uuid, (Object)runner);
         }

         response.setResult(runner.run(request.getStatement()));
         if (LogVault.isTraceEnabled(LogVault.$dmlparser)) {
            LogVault.trace((LogVault)LogVault.$dmlparser, (String)"{} - Parser response is: {}", (Object)uuid, (Object)response);
         }

         if (!response.getResult().matched) {
            throw new NonParseableSQLException(request.getStatement(), request.getOperation().name);
         }
      }
   }

   public void obtainSchema(SQLParserRequest request, SQLParserResponse response) {
      Collection schemas = new ArrayList();
      ParseTreeUtils.collectNodes(response.getResult().parseTreeRoot, (input) -> {
         return input.getLabel().equals(SQLParserRule.SCHEMA.rule);
      }, schemas);
      if (!schemas.isEmpty()) {
         Node schemaNode = (Node)((ArrayList)schemas).get(0);
         String schemaText = request.getStatement().substring(schemaNode.getStartIndex(), schemaNode.getEndIndex());
         String schema = SQLParserHelper.formatColumn(schemaText);
         response.setSchema(schema);
      }

   }

   public void obtainTable(SQLParserRequest request, SQLParserResponse response) {
      Collection tables = new ArrayList();
      ParseTreeUtils.collectNodes(response.getResult().parseTreeRoot, (input) -> {
         return input.getLabel().equals(SQLParserRule.TABLE.rule);
      }, tables);
      if (!tables.isEmpty()) {
         Node tableNode = (Node)((ArrayList)tables).get(0);
         String tableText = request.getStatement().substring(tableNode.getStartIndex(), tableNode.getEndIndex());
         String table = SQLParserHelper.formatColumn(tableText);
         response.setTable(table);
      }

   }

   public void obtainValues(SQLParserRequest request, SQLParserResponse response) {
      Collection columns = new ArrayList();
      ParseTreeUtils.collectNodes(response.getResult().parseTreeRoot, (input) -> {
         return input.getLabel().equals(SQLParserRule.COLUMN.rule);
      }, columns);
      Collection values = new ArrayList();
      ParseTreeUtils.collectNodes(response.getResult().parseTreeRoot, (input) -> {
         return input.getLabel().equals(SQLParserRule.VALUE.rule);
      }, values);

      for(int i = 0; i < columns.size(); ++i) {
         Node columnNode = (Node)((ArrayList)columns).get(i);
         String columnText = request.getStatement().substring(columnNode.getStartIndex(), columnNode.getEndIndex());
         String column = SQLParserHelper.formatColumn(columnText);
         Node valueNode = (Node)((ArrayList)values).get(i);
         String valueText = request.getStatement().substring(valueNode.getStartIndex(), valueNode.getEndIndex());
         String value = SQLParserHelper.formatValue(valueText);
         response.getOldValuesReal().put(column, Optional.ofNullable(value));
         response.getNewValuesReal().putIfAbsent(column, Optional.ofNullable(value));
      }

   }

   public void reorderColumns(SQLParserRequest request, SQLParserResponse response) {
      Map oldValuesReal = new LinkedHashMap();
      Map newValuesReal = new LinkedHashMap();
      response.getOldValuesVirtual().clear();
      response.getNewValuesVirtual().clear();
      Iterator var5 = request.getTable().getColumns().entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry entry = (Map.Entry)var5.next();
         Optional oldValue = (Optional)response.getOldValuesReal().get(((TableColumn)entry.getValue()).getName());
         Optional newValue = (Optional)response.getNewValuesReal().get(((TableColumn)entry.getValue()).getName());
         oldValuesReal.putIfAbsent(((TableColumn)entry.getValue()).getName(), oldValue);
         newValuesReal.putIfAbsent(((TableColumn)entry.getValue()).getName(), newValue);
      }

      response.getOldValuesReal().forEach((columnName, columnValue) -> {
         if (!request.getTable().getColumnsNames().containsKey(columnName) && !PseudoColumn.upperMap.containsKey(columnName)) {
            throw new MissingColumnsException(OracleCDCOriginError.ORACLE_CDC_1183, request.getStatement(), request.getTable().getColumns());
         }
      });
      response.getNewValuesReal().forEach((columnName, columnValue) -> {
         if (!request.getTable().getColumnsNames().containsKey(columnName) && !PseudoColumn.upperMap.containsKey(columnName)) {
            throw new MissingColumnsException(OracleCDCOriginError.ORACLE_CDC_1184, request.getStatement(), request.getTable().getColumns());
         }
      });
      PseudoColumn.upperMap.forEach((name, pseudocolumns) -> {
         if (request.getTable().getColumnsNames().get(name) != null) {
            LogVault.debug("Table {}.{} contains a column with same name as an Oracle pseudocolumn. Treating it as a regular column: {}", request.getTable().getSchema(), request.getTable().getName(), name);
         } else {
            Optional oldValue = (Optional)response.getOldValuesReal().get(name);
            Optional newValue = (Optional)response.getNewValuesReal().get(name);
            if (oldValue != null && newValue != null) {
               response.getOldValuesVirtual().putIfAbsent(name, oldValue);
               response.getNewValuesVirtual().putIfAbsent(name, newValue);
            }
         }

      });
      response.getOldValuesReal().clear();
      response.getNewValuesReal().clear();
      response.getOldValuesReal().putAll(oldValuesReal);
      response.getNewValuesReal().putAll(newValuesReal);
   }
}
