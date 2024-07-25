package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import java.sql.JDBCType;
import java.util.LinkedHashMap;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class ColumnDescriptionBasic {
   private final int type;
   private final String datatype;
   private final int size;
   private final int precision;
   private final int scale;
   private final boolean signed;
   private final boolean currency;

   public ColumnDescriptionBasic(TableColumn column) {
      if (column.getVariety().getJdbc() != null) {
         this.type = column.getVariety().getJdbc().getVendorTypeNumber();
         this.datatype = column.getVariety().getJdbc().getName();
      } else {
         this.type = JDBCType.OTHER.getVendorTypeNumber();
         this.datatype = JDBCType.OTHER.getName();
      }

      this.size = column.getLength().intValue();
      this.precision = column.getPrecision().intValue();
      this.scale = column.getScale().intValue();
      this.signed = true;
      this.currency = true;
   }

   public int getType() {
      return this.type;
   }

   public String getDatatype() {
      return this.datatype;
   }

   public int getSize() {
      return this.size;
   }

   public int getPrecision() {
      return this.precision;
   }

   public int getScale() {
      return this.scale;
   }

   public boolean isSigned() {
      return this.signed;
   }

   public boolean isCurrency() {
      return this.currency;
   }

   public LinkedHashMap toMap() {
      LinkedHashMap values = new LinkedHashMap();
      values.put("datatype", Field.create(this.datatype));
      values.put("size", Field.create(this.size));
      values.put("precision", Field.create(this.precision));
      values.put("scale", Field.create(this.scale));
      values.put("signed", Field.create(this.signed));
      values.put("currency", Field.create(this.currency));
      return values;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("type", this.type).append("datatype", this.datatype).append("size", this.size).append("precision", this.precision).append("scale", this.scale).append("signed", this.signed).append("currency", this.currency).toString();
   }
}
