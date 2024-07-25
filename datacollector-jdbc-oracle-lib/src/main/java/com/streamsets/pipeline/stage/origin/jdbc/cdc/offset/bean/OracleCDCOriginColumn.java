package com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import java.math.BigDecimal;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class OracleCDCOriginColumn {
   @JsonIncluded
   private Long id;
   @JsonIncluded
   private BigDecimal object;
   @JsonIncluded
   private String name;
   @JsonIncluded
   private String type;
   @JsonIncluded
   private Long length;
   @JsonIncluded
   private Long precision;
   @JsonIncluded
   private Long scale;

   public OracleCDCOriginColumn() {
   }

   public OracleCDCOriginColumn(TableColumn column) {
      this();
      this.setId(column.getId());
      this.setObject(column.getObject());
      this.setName(column.getName());
      this.setType(column.getType());
      this.setLength(column.getLength());
      this.setPrecision(column.getPrecision());
      this.setScale(column.getScale());
   }

   public Long getId() {
      return this.id;
   }

   public void setId(Long id) {
      this.id = id;
   }

   public BigDecimal getObject() {
      return this.object;
   }

   public void setObject(BigDecimal object) {
      this.object = object;
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public String getType() {
      return this.type;
   }

   public void setType(String type) {
      this.type = type;
   }

   public Long getLength() {
      return this.length;
   }

   public void setLength(Long length) {
      this.length = length;
   }

   public Long getPrecision() {
      return this.precision;
   }

   public void setPrecision(Long precision) {
      this.precision = precision;
   }

   public Long getScale() {
      return this.scale;
   }

   public void setScale(Long scale) {
      this.scale = scale;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("id", this.id).append("object", this.object).append("name", this.name).append("type", this.type).append("length", this.length).append("precision", this.precision).append("scale", this.scale).toString();
   }
}
