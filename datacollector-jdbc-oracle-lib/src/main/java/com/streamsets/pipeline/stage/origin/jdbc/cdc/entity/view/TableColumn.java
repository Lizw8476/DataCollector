package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.ColumnMode;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleColumnType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleDataType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleMasterDataType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.OracleCDCOriginColumn;
import java.math.BigDecimal;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.jdbi.v3.core.mapper.reflect.ColumnName;

public class TableColumn {
   private Long id;
   private BigDecimal object;
   private String name;
   private String type;
   private Long length;
   private Long precision;
   private Long scale;
   private ColumnMode mode;
   private OracleColumnType variety;

   public TableColumn() {
   }

   public TableColumn(OracleCDCOriginColumn column) {
      this();
      this.id = column.getId();
      this.object = column.getObject();
      this.name = column.getName();
      this.type = column.getType();
      this.length = column.getLength();
      this.precision = column.getPrecision();
      this.scale = column.getScale();
   }

   public TableColumn(TableColumn column) {
      this();
      this.id = column.getId();
      this.object = column.getObject();
      this.name = column.getName();
      this.type = column.getType();
      this.length = column.getLength();
      this.precision = column.getPrecision();
      this.scale = column.getScale();
   }

   public Long getId() {
      return this.id;
   }

   @ColumnName("segment_column_id")
   public void setId(Long id) {
      this.id = id;
   }

   public BigDecimal getObject() {
      return this.object;
   }

   @ColumnName("obj#")
   public void setObject(BigDecimal object) {
      this.object = object;
   }

   public String getName() {
      return this.name;
   }

   @ColumnName("column_name")
   public void setName(String name) {
      this.name = name;
   }

   public String getType() {
      return this.type;
   }

   @ColumnName("data_type")
   public void setType(String type) {
      this.type = type;
   }

   public Long getLength() {
      return this.length;
   }

   @ColumnName("data_length")
   public void setLength(Long length) {
      this.length = length;
   }

   public Long getPrecision() {
      return this.precision;
   }

   @ColumnName("data_precision")
   public void setPrecision(Long precision) {
      this.precision = precision;
   }

   public Long getScale() {
      return this.scale;
   }

   @ColumnName("data_scale")
   public void setScale(Long scale) {
      this.scale = scale;
   }

   public ColumnMode getMode() {
      return this.mode;
   }

   public void setMode(ColumnMode mode) {
      this.mode = mode;
   }

   public OracleColumnType getVariety() {
      return this.variety;
   }

   public void setVariety(OracleColumnType variety) {
      this.variety = variety;
   }

   public void variety() {
      this.setVariety(OracleMasterDataType.variety(this));
      if (this.getLength() == null) {
         this.setLength(this.getVariety().getType() == null ? 0L : this.getVariety().getType().length);
      }

      if (this.getPrecision() == null) {
         this.setPrecision(this.getVariety().getType() == null ? 0L : this.getVariety().getType().precision);
      }

      if (this.getScale() == null) {
         this.setScale(this.getVariety().getType() == null ? 0L : this.getVariety().getType().scale);
      }

   }

   public int maxSize(OracleCDCOriginRealm realm) {
      int size = -1;
      switch (OracleDataType.valueOf(this.getType())) {
         case BLOB:
            realm.getConfiguration().data.lobMaxSizes.get(OracleDataType.BLOB);
            break;
         case CLOB:
            realm.getConfiguration().data.lobMaxSizes.get(OracleDataType.CLOB);
            break;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1201, new Object[]{this.getType()});
      }

      return size;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("id", this.id).append("object", this.object).append("name", this.name).append("type", this.type).append("length", this.length).append("precision", this.precision).append("scale", this.scale).append("mode", this.mode).append("variety", this.variety).toString();
   }
}
