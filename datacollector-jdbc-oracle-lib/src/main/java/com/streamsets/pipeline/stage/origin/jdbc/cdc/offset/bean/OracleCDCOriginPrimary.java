package com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TablePrimaryKeyColumn;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class OracleCDCOriginPrimary {
   @JsonIncluded
   private Long position;
   @JsonIncluded
   private String name;

   public OracleCDCOriginPrimary() {
   }

   public OracleCDCOriginPrimary(TablePrimaryKeyColumn primary) {
      this();
      this.setPosition(primary.getPosition());
      this.setName(primary.getName());
   }

   public Long getPosition() {
      return this.position;
   }

   public void setPosition(Long position) {
      this.position = position;
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("position", this.position).append("name", this.name).toString();
   }
}
