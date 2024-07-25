package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import java.sql.JDBCType;
import java.util.LinkedHashMap;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class ColumnDescriptionRich {
   private final Long id;
   private final int jdbcType;
   private final String jdbcName;
   private final String type;
   private final Long length;
   private final Long precision;
   private final Long scale;

   public ColumnDescriptionRich(TableColumn column) {
      this.id = column.getId();
      if (column.getVariety().getJdbc() != null) {
         this.jdbcType = column.getVariety().getJdbc().getVendorTypeNumber();
         this.jdbcName = column.getVariety().getJdbc().getName();
      } else {
         this.jdbcType = JDBCType.OTHER.getVendorTypeNumber();
         this.jdbcName = JDBCType.OTHER.getName();
      }

      this.type = column.getType();
      this.length = column.getLength();
      this.precision = column.getPrecision();
      this.scale = column.getScale();
   }

   public Long getId() {
      return this.id;
   }

   public int getJdbcType() {
      return this.jdbcType;
   }

   public String getJdbcName() {
      return this.jdbcName;
   }

   public String getType() {
      return this.type;
   }

   public Long getLength() {
      return this.length;
   }

   public Long getPrecision() {
      return this.precision;
   }

   public Long getScale() {
      return this.scale;
   }

   public LinkedHashMap toMap() {
      LinkedHashMap values = new LinkedHashMap();
      values.put("id", Field.create(this.id));
      values.put("jdbcType", Field.create(this.jdbcType));
      values.put("jdbcName", Field.create(this.jdbcName));
      values.put("type", Field.create(this.type));
      values.put("length", Field.create(this.length));
      values.put("precision", Field.create(this.precision));
      values.put("scale", Field.create(this.scale));
      return values;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("id", this.id).append("jdbcType", this.jdbcType).append("jdbcName", this.jdbcName).append("type", this.type).append("length", this.length).append("precision", this.precision).append("scale", this.scale).toString();
   }
}
