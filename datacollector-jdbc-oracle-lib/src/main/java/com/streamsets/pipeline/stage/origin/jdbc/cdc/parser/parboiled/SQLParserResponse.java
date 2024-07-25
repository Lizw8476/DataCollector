package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.LobHeaders;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.PseudoColumn;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.parboiled.support.ParsingResult;

public class SQLParserResponse {
   protected ParsingResult result;
   protected String schema;
   protected String table;
   private final LobHeaders lobHeaders = new LobHeaders();
   protected final Map oldValuesReal = new LinkedHashMap();
   protected final Map newValuesReal = new LinkedHashMap();
   protected final Map oldValuesVirtual = new LinkedHashMap();
   protected final Map newValuesVirtual = new LinkedHashMap();
   protected final Map oldBagValuesReal = new LinkedHashMap();
   protected final Map newBagValuesReal = new LinkedHashMap();
   protected final Map oldBagValuesVirtual = new LinkedHashMap();
   protected final Map newBagValuesVirtual = new LinkedHashMap();

   public Map pseudocolumns(Map columns) {
      Map pseudocolumns = new LinkedHashMap();
      Map lowerCaseColumns = new LinkedHashMap();
      Iterator var5 = columns.entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry column = (Map.Entry)var5.next();
         String lowerCaseColumnKey = ((String)column.getKey()).toLowerCase();
         ((Map)lowerCaseColumns.computeIfAbsent(lowerCaseColumnKey, (key) -> {
            return new LinkedHashMap();
         })).put((String)column.getKey(), (String)column.getValue());
      }

      PseudoColumn[] var11 = PseudoColumn.values();
      int var7 = var11.length;

      for(int var8 = 0; var8 < var7; ++var8) {
         PseudoColumn pseudocolumn = var11[var8];
         Map column = (Map)lowerCaseColumns.get(pseudocolumn.getLower());
         if (column != null) {
            pseudocolumns.putAll(column);
         }
      }

      return pseudocolumns;
   }

   public ParsingResult getResult() {
      return this.result;
   }

   public void setResult(ParsingResult result) {
      this.result = result;
   }

   public String getSchema() {
      return this.schema;
   }

   public void setSchema(String schema) {
      this.schema = schema;
   }

   public String getTable() {
      return this.table;
   }

   public void setTable(String table) {
      this.table = table;
   }

   public LobHeaders getLobHeaders() {
      return this.lobHeaders;
   }

   public Map getOldValuesReal() {
      return this.oldValuesReal;
   }

   public Map getNewValuesReal() {
      return this.newValuesReal;
   }

   public Map getOldValuesVirtual() {
      return this.oldValuesVirtual;
   }

   public Map getNewValuesVirtual() {
      return this.newValuesVirtual;
   }

   public Map getOldBagValuesReal() {
      return this.oldBagValuesReal;
   }

   public Map getNewBagValuesReal() {
      return this.newBagValuesReal;
   }

   public Map getOldBagValuesVirtual() {
      return this.oldBagValuesVirtual;
   }

   public Map getNewBagValuesVirtual() {
      return this.newBagValuesVirtual;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("result.matched", this.result.matched).append("result.parseErrors", StringUtils.join(this.result.parseErrors, "\n")).append("schema", this.schema).append("table", this.table).toString();
   }
}
