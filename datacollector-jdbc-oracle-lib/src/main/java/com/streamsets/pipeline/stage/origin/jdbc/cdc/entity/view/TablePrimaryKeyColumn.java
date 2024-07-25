package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.OracleCDCOriginPrimary;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.jdbi.v3.core.mapper.reflect.ColumnName;

public class TablePrimaryKeyColumn {
   private Long position;
   private String name;

   public TablePrimaryKeyColumn() {
   }

   public TablePrimaryKeyColumn(OracleCDCOriginPrimary primary) {
      this();
      this.position = primary.getPosition();
      this.name = primary.getName();
   }

   public TablePrimaryKeyColumn(TablePrimaryKeyColumn primary) {
      this();
      this.position = primary.getPosition();
      this.name = primary.getName();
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

   @ColumnName("column_name")
   public void setName(String name) {
      this.name = name;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("position", this.position).append("name", this.name).toString();
   }
}
