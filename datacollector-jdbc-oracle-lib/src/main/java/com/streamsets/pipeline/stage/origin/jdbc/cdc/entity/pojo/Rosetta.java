package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.OracleCDCOriginOffset;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled.SQLParserResponse;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class Rosetta {
   protected final LogMinerRecord logMinerRecord;
   protected final OracleCDCOriginOffset offset;
   protected final LobHeaders lobHeaders = new LobHeaders();
   protected final Map oldValuesReal = new LinkedHashMap();
   protected final Map newValuesReal = new LinkedHashMap();
   protected final Map oldValuesVirtual = new LinkedHashMap();
   protected final Map newValuesVirtual = new LinkedHashMap();
   protected final Map oldBagValuesReal = new LinkedHashMap();
   protected final Map newBagValuesReal = new LinkedHashMap();
   protected final Map oldBagValuesVirtual = new LinkedHashMap();
   protected final Map newBagValuesVirtual = new LinkedHashMap();

   public Rosetta(Operation operation) {
      this.logMinerRecord = operation.getRecord();
      this.offset = operation.getOffset();
   }

   public Rosetta(Operation operation, SQLParserResponse response) {
      this.logMinerRecord = operation.getRecord();
      this.offset = operation.getOffset();
      this.lobHeaders.putAll(response.getLobHeaders());
      this.oldValuesReal.putAll(response.getOldValuesReal());
      this.newValuesReal.putAll(response.getNewValuesReal());
      this.oldValuesVirtual.putAll(response.getOldValuesVirtual());
      this.newValuesVirtual.putAll(response.getNewValuesVirtual());
      this.oldBagValuesReal.putAll(response.getOldBagValuesReal());
      this.newBagValuesReal.putAll(response.getNewBagValuesReal());
      this.oldBagValuesVirtual.putAll(response.getOldBagValuesVirtual());
      this.newBagValuesVirtual.putAll(response.getNewBagValuesVirtual());
   }

   public LogMinerRecord getLogMinerRecord() {
      return this.logMinerRecord;
   }

   public OracleCDCOriginOffset getOffset() {
      return this.offset;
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
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("logMinerRecord", StringUtils.join(new LogMinerRecord[]{this.logMinerRecord})).append("lobHeaders", StringUtils.join(new LobHeaders[]{this.lobHeaders})).append("oldValues", StringUtils.join(new Map[]{this.oldValuesReal})).append("newValues", StringUtils.join(new Map[]{this.newValuesReal})).append("oldValuesVirtual", StringUtils.join(new Map[]{this.oldValuesVirtual})).append("newValuesVirtual", StringUtils.join(new Map[]{this.newValuesVirtual})).append("oldBagValues", StringUtils.join(new Map[]{this.oldBagValuesReal})).append("newBagValues", StringUtils.join(new Map[]{this.newBagValuesReal})).append("oldBagValuesVirtual", StringUtils.join(new Map[]{this.oldBagValuesVirtual})).append("newBagValuesVirtual", StringUtils.join(new Map[]{this.newBagValuesVirtual})).toString();
   }
}
