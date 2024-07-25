package com.streamsets.pipeline.lib.jdbc.parser.sql;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.lib.jdbc.OracleCDCOperation;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.Pseudocolumn;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.parboiled.Node;
import org.parboiled.Rule;
import org.parboiled.parserunners.BasicParseRunner;
import org.parboiled.parserunners.ParseRunner;
import org.parboiled.support.ParseTreeUtils;
import org.parboiled.support.ParsingResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SQLParserUtils {
   private static final Logger LOG = LoggerFactory.getLogger(SQLParserUtils.class);
   private static final String NULL_STRING = "NULL";

   private SQLParserUtils() {
   }

   public static TableMetadata process(SQLParser parser, String sql, int type, boolean allowNulls, boolean caseSensitive, Set columnsExpected) throws UnparseableSQLException {
      return process(parser, sql, type, allowNulls, caseSensitive, false, columnsExpected);
   }

   public static TableMetadata process(SQLParser parser, String sql, int type, boolean allowNulls, boolean caseSensitive, boolean lobsEnabled, Set columnsExpected) throws UnparseableSQLException {
      TableMetadata tableMetadata = new TableMetadata();
      if (StringUtils.isEmpty(sql)) {
         throw new UnparseableEmptySQLException(sql);
      } else {
         Rule parseRule;
         switch (OracleCDCOperation.fromOpCode(type)) {
            case INSERT:
               parseRule = parser.Insert();
               break;
            case UPDATE:
            case SELECT_FOR_UPDATE:
               parseRule = parser.Update();
               break;
            case DELETE:
               parseRule = parser.Delete();
               break;
            case LOB_ERASE:
            case LOB_TRIM:
            case LOB_WRITE:
               if (lobsEnabled) {
                  parseRule = parser.LobOperation();
                  break;
               }
            default:
               throw new UnparseableSQLException(sql);
         }

         ParseRunner runner = new BasicParseRunner(parseRule);
         ParsingResult result = runner.run(sql);
         if (!result.matched) {
            throw new UnparseableSQLException(sql);
         } else {
            Collection schemaList = new ArrayList();
            ParseTreeUtils.collectNodes(result.parseTreeRoot, (input) -> {
               return input.getLabel().equals("Schema");
            }, schemaList);
            String tableName;
            if (!schemaList.isEmpty()) {
               Node schemaNode = (Node)((ArrayList)schemaList).get(0);
               String schemaName = sql.substring(schemaNode.getStartIndex(), schemaNode.getEndIndex());
               tableName = formatName(schemaName, caseSensitive);
               tableMetadata.setSchema(tableName);
            }

            Collection tableList = new ArrayList();
            ParseTreeUtils.collectNodes(result.parseTreeRoot, (input) -> {
               return input.getLabel().equals("Table");
            }, tableList);
            if (!tableList.isEmpty()) {
               Node tableNode = (Node)((ArrayList)tableList).get(0);
               tableName = sql.substring(tableNode.getStartIndex(), tableNode.getEndIndex());
               String table = formatName(tableName, caseSensitive);
               tableMetadata.setTable(table);
            }

            Collection names = new ArrayList();
            ParseTreeUtils.collectNodes(result.parseTreeRoot, (input) -> {
               return input.getLabel().equals("ColumnName");
            }, names);
            Collection values = new ArrayList();
            ParseTreeUtils.collectNodes(result.parseTreeRoot, (input) -> {
               return input.getLabel().equals("ColumnValue");
            }, values);
            Map colVals = new LinkedHashMap();

            for(int i = 0; i < names.size(); ++i) {
               Node name = (Node)((ArrayList)names).get(i);
               Node val = (Node)((ArrayList)values).get(i);
               String colName = sql.substring(name.getStartIndex(), name.getEndIndex());
               String key = formatName(colName, caseSensitive);
               if (!colVals.containsKey(key)) {
                  colVals.put(key, formatValue(sql.substring(val.getStartIndex(), val.getEndIndex())));
               }
            }

            putAbsentColumns(colVals, allowNulls, columnsExpected);
            Map whereValues = new LinkedHashMap();
            Collection whereRoots = new ArrayList();
            ParseTreeUtils.collectNodes(result.parseTreeRoot, (input) -> {
               return input.getLabel().equals("WhereClause");
            }, whereRoots);
            Iterator var34 = whereRoots.iterator();

            while(var34.hasNext()) {
               Node whereRoot = (Node)var34.next();
               Collection namesWhere = new ArrayList();
               ParseTreeUtils.collectNodes(whereRoot, (input) -> {
                  return input.getLabel().equals("ColumnName");
               }, namesWhere);
               Collection valuesWhere = new ArrayList();
               ParseTreeUtils.collectNodes(whereRoot, (input) -> {
                  return input.getLabel().equals("ColumnValue");
               }, valuesWhere);

               for(int i = 0; i < namesWhere.size(); ++i) {
                  Node nameWhere = (Node)((ArrayList)namesWhere).get(i);
                  Node valueWhere = (Node)((ArrayList)valuesWhere).get(i);
                  String columnName = sql.substring(nameWhere.getStartIndex(), nameWhere.getEndIndex());
                  String columnNameKey = formatName(columnName, caseSensitive);
                  if (!whereValues.containsKey(columnNameKey)) {
                     whereValues.put(columnNameKey, formatValue(sql.substring(valueWhere.getStartIndex(), valueWhere.getEndIndex())));
                  }
               }
            }

            if (lobsEnabled && OracleCDCOperation.isLobOperation(type)) {
               addLobColumns(colVals, sql, result, type);
            }

            tableMetadata.setColumns(colVals);
            tableMetadata.setWhereValues(whereValues);
            return tableMetadata;
         }
      }
   }

   private static void addLobColumns(Map colVals, String sql, ParsingResult parsedSql, int type) throws UnparseableSQLException {
      Collection declarationNodes = new ArrayList();
      ParseTreeUtils.collectNodes(parsedSql.parseTreeRoot, (input) -> {
         return input.getLabel().equals("Declaration");
      }, declarationNodes);
      Map declarations = getDeclarations(sql, declarationNodes);
      String lobTarget = getLobTarget(sql, parsedSql);
      String lobType = (String)declarations.get(lobTarget);
      if (lobType != null && LobType.fromString(lobType) != null) {
         Node lobLengthNode = ParseTreeUtils.findNodeByLabel(parsedSql.parseTreeRoot, "LobLen");
         String lobLength = sql.substring(lobLengthNode.getStartIndex(), lobLengthNode.getEndIndex());
         Node lobOffsetNode = ParseTreeUtils.findNodeByLabel(parsedSql.parseTreeRoot, "LobOffset");
         String lobOffset = type == OracleCDCOperation.LOB_TRIM.getCode() ? "" : sql.substring(lobOffsetNode.getStartIndex(), lobOffsetNode.getEndIndex());
         String lobColumn = getLobColumn(sql, parsedSql);
         if (type == OracleCDCOperation.LOB_WRITE.getCode()) {
            String lobContent = getLobContent(sql, parsedSql);
            colVals.put(lobColumn, lobContent);
         }

         MetaHeader.addToMap(colVals, lobColumn, lobType, lobLength, lobOffset);
      } else {
         throw new UnparseableSQLException(sql);
      }
   }

   private static String getLobContent(String sql, ParsingResult parsedSql) throws UnparseableSQLException {
      verifyBuffer(sql, parsedSql);
      Node lobContentNode = ParseTreeUtils.findNodeByLabel(parsedSql.parseTreeRoot, "BlobContent");
      if (lobContentNode == null) {
         lobContentNode = ParseTreeUtils.findNodeByLabel(parsedSql.parseTreeRoot, "ClobContent");
      }

      return sql.substring(lobContentNode.getStartIndex(), lobContentNode.getEndIndex());
   }

   private static Map getDeclarations(String sql, Collection declarations) {
      Map results = new HashMap();
      Iterator var3 = declarations.iterator();

      while(var3.hasNext()) {
         Node declaration = (Node)var3.next();
         Node variableNameNode = ParseTreeUtils.findNodeByLabel(declaration, "VarName");
         Node variableTypeNode = ParseTreeUtils.findNodeByLabel(declaration, "VarType");
         String variableName = sql.substring(variableNameNode.getStartIndex(), variableNameNode.getEndIndex());
         String variableType = sql.substring(variableTypeNode.getStartIndex(), variableTypeNode.getEndIndex());
         results.put(variableName, variableType);
      }

      return results;
   }

   private static String getLobTarget(String sql, ParsingResult parsedSql) throws UnparseableSQLException {
      ArrayList lobTargets = new ArrayList();
      ParseTreeUtils.collectNodes(parsedSql.parseTreeRoot, (input) -> {
         return input.getLabel().equals("LobTarget");
      }, lobTargets);
      if (lobTargets.isEmpty()) {
         throw new UnparseableSQLException(sql);
      } else {
         String lobTargetName = sql.substring(((Node)lobTargets.get(0)).getStartIndex(), ((Node)lobTargets.get(0)).getEndIndex());

         for(int i = 1; i < lobTargets.size(); ++i) {
            if (!lobTargetName.equals(sql.substring(((Node)lobTargets.get(i)).getStartIndex(), ((Node)lobTargets.get(i)).getEndIndex()))) {
               throw new UnparseableSQLException(sql);
            }
         }

         return lobTargetName;
      }
   }

   private static String getLobColumn(String sql, ParsingResult parsedSql) throws UnparseableSQLException {
      Node lobColumnNode = ParseTreeUtils.findNodeByLabel(parsedSql.parseTreeRoot, "LobColumn");
      if (lobColumnNode == null) {
         throw new UnparseableSQLException(sql);
      } else {
         Node columnNameNode = ParseTreeUtils.findNodeByLabel(lobColumnNode, "Escaped");
         return sql.substring(columnNameNode.getStartIndex(), columnNameNode.getEndIndex());
      }
   }

   private static void verifyBuffer(String sql, ParsingResult parsedSql) throws UnparseableSQLException {
      ArrayList bufferNodes = new ArrayList();
      ParseTreeUtils.collectNodes(parsedSql.parseTreeRoot, (input) -> {
         return input.getLabel().equals("LobBuffer");
      }, bufferNodes);
      if (bufferNodes.isEmpty()) {
         throw new UnparseableSQLException(sql);
      } else {
         String bufferName = sql.substring(((Node)bufferNodes.get(0)).getStartIndex(), ((Node)bufferNodes.get(0)).getEndIndex());

         for(int i = 1; i < bufferNodes.size(); ++i) {
            if (!bufferName.equals(sql.substring(((Node)bufferNodes.get(i)).getStartIndex(), ((Node)bufferNodes.get(i)).getEndIndex()))) {
               throw new UnparseableSQLException(sql);
            }
         }

      }
   }

   public static void putAbsentColumns(Map colVals, boolean allowNulls, Set columnsExpected) {
      if (allowNulls && columnsExpected != null) {
         columnsExpected.forEach((col) -> {
            colVals.putIfAbsent(col, null);
         });
      }

   }

   private static String formatName(String columnName, boolean caseSensitive) {
      String returnValue = format(columnName);
      return caseSensitive ? returnValue : returnValue.toUpperCase();
   }

   private static String formatValue(String value) {
      if (value != null && !"NULL".equalsIgnoreCase(value)) {
         String returnValue = format(value);
         return returnValue.replaceAll("''", "'");
      } else {
         return null;
      }
   }

   @VisibleForTesting
   public static String format(String columnName) {
      byte stripCount;
      if (columnName.startsWith("\"'")) {
         stripCount = 2;
      } else {
         if (!columnName.startsWith("\"") && !columnName.startsWith("'")) {
            return columnName;
         }

         stripCount = 1;
      }

      return columnName.substring(stripCount, columnName.length() - stripCount);
   }

   public static Map filterPseudocolumns(Map columns) {
      Map pseudocolumns = new LinkedHashMap();
      Map lowerCaseColumns = new LinkedHashMap();
      Iterator var4 = columns.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry column = (Map.Entry)var4.next();
         String lowerCaseColumnKey = ((String)column.getKey()).toLowerCase();
         ((Map)lowerCaseColumns.computeIfAbsent(lowerCaseColumnKey, (key) -> {
            return new LinkedHashMap();
         })).put((String)column.getKey(), (String)column.getValue());
      }

      Pseudocolumn[] var10 = Pseudocolumn.values();
      int var6 = var10.length;

      for(int var7 = 0; var7 < var6; ++var7) {
         Pseudocolumn pseudocolumn = var10[var7];
         Map column = (Map)lowerCaseColumns.get(pseudocolumn.getName());
         if (column != null) {
            pseudocolumns.putAll(column);
         }
      }

      return pseudocolumns;
   }
}
