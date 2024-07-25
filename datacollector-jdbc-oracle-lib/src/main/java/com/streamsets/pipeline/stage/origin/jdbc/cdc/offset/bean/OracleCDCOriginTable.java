package com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import com.streamsets.pipeline.api.ext.json.JsonRule;
import com.streamsets.pipeline.api.ext.json.JsonRuleParameter;
import com.streamsets.pipeline.api.ext.json.JsonRule.Format;
import com.streamsets.pipeline.api.ext.json.JsonRule.Strategy;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class OracleCDCOriginTable {
   @JsonIncluded
   private Long base;
   @JsonIncluded
   private Long change;
   @JsonIncluded
   @JsonRule(
      strategy = Strategy.BUILTIN,
      format = Format.LOCAL_DATE_TIME,
      parameters = {@JsonRuleParameter(
   key = "zoneId",
   name = "zoneId"
)}
   )
   private LocalDateTime instant;
   @JsonIncluded
   private String schema;
   @JsonIncluded
   private String name;
   @JsonIncluded
   private Long object;
   @JsonIncluded
   private LinkedHashMap columns = new LinkedHashMap();
   @JsonIncluded
   private LinkedHashMap primary = new LinkedHashMap();

   public OracleCDCOriginTable() {
   }

   public OracleCDCOriginTable(TableObject table) {
      this.base = table.getBase();
      this.change = table.getChange();
      this.instant = table.getInstant();
      this.schema = table.getSchema();
      this.name = table.getName();
      this.object = table.getObject();
      table.getColumns().forEach((id, columnObject) -> {
         this.columns.put(id, new OracleCDCOriginColumn(columnObject));
      });
      table.getPrimary().forEach((position, primaryObject) -> {
         this.primary.put(position, new OracleCDCOriginPrimary(primaryObject));
      });
   }

   public Long getBase() {
      return this.base;
   }

   public void setBase(Long base) {
      this.base = base;
   }

   public Long getChange() {
      return this.change;
   }

   public void setChange(Long change) {
      this.change = change;
   }

   public LocalDateTime getInstant() {
      return this.instant;
   }

   public void setInstant(LocalDateTime instant) {
      this.instant = instant;
   }

   public String getSchema() {
      return this.schema;
   }

   public void setSchema(String schema) {
      this.schema = schema;
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public Long getObject() {
      return this.object;
   }

   public void setObject(Long object) {
      this.object = object;
   }

   public LinkedHashMap getColumns() {
      return this.columns;
   }

   public void setColumns(LinkedHashMap columns) {
      this.columns = columns;
   }

   public LinkedHashMap getPrimary() {
      return this.primary;
   }

   public void setPrimary(LinkedHashMap primary) {
      this.primary = primary;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("schema", this.schema).append("name", this.name).append("object", this.object).append("columns", this.columns).append("primary", this.primary).toString();
   }
}
