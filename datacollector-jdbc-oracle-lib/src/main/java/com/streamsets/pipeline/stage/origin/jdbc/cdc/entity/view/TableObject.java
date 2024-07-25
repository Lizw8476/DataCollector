package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.ColumnDescriptionBasic;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.ColumnDescriptionRich;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.ColumnMode;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.OracleCDCOriginTable;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.jdbi.v3.core.mapper.reflect.ColumnName;

public class TableObject {
   private Long base;
   private Long change;
   private LocalDateTime instant;
   private String schema;
   private String name;
   private Long object;
   private Map columns;
   private Map primary;
   private Map columnsNames;
   private Map primaryNames;
   private Map columnsBasic;
   private Map columnsRich;
   private Map primaryBasic;
   private Map primaryRich;
   private String jsonColumnsBasic;
   private String jsonColumnsRich;
   private String jsonPrimaryBasic;
   private String jsonPrimaryRich;
   private String[] rawColumns;
   private String[] namedColumns;

   public TableObject() {
      this.columns = new LinkedHashMap();
      this.primary = new LinkedHashMap();
      this.columnsNames = new LinkedHashMap();
      this.primaryNames = new LinkedHashMap();
      this.columnsBasic = new LinkedHashMap();
      this.columnsRich = new LinkedHashMap();
      this.primaryBasic = new LinkedHashMap();
      this.primaryRich = new LinkedHashMap();
   }

   public TableObject(TableObject table) {
      this();
      this.setBase(table.getBase());
      this.setChange(table.getChange());
      this.setInstant(table.getInstant());
      this.setSchema(table.getSchema());
      this.setName(table.getName());
      this.setObject(table.getObject());
      table.getColumns().forEach((position, column) -> {
         this.getColumns().put(position, new TableColumn(column));
      });
      table.getPrimary().forEach((position, column) -> {
         this.getPrimary().put(position, new TablePrimaryKeyColumn(column));
      });
   }

   public TableObject(OracleCDCOriginTable table) {
      this();
      this.base = table.getBase();
      this.change = table.getChange();
      this.instant = table.getInstant();
      this.schema = table.getSchema();
      this.name = table.getName();
      this.object = table.getObject();
   }

   public TableObject(String schema, String name, Long object) {
      this();
      this.schema = schema;
      this.name = name;
      this.object = object;
   }

   public void addColumn(TableColumn newColumn) {
      Long position = this.seekColumn(newColumn);
      if (position == null) {
         position = (Long)Collections.max(this.columns.keySet()) + 1L;
      }

      newColumn.setId(position);
      newColumn.setType(newColumn.getType().toUpperCase());
      this.columns.put(position, newColumn);
   }

   public void modifyColumn(TableColumn newColumn) {
      Long position = this.seekColumn(newColumn);
      if (position != null) {
         TableColumn oldColumn = (TableColumn)this.columns.get(position);
         newColumn.setId(position);
         if (newColumn.getType() == null) {
            newColumn.setType(oldColumn.getType());
         } else {
            newColumn.setType(newColumn.getType().toUpperCase());
         }

         this.columns.put(position, newColumn);
      }

   }

   public void renameColumn(String oldName, String newName) {
      Long position = this.seekColumn(oldName);
      if (position != null) {
         ((TableColumn)this.columns.get(position)).setName(newName);
      }

   }

   public void dropColumn(String newColumn) {
      Long position = this.seekColumn(newColumn);
      if (position != null) {
         this.columns.remove(position);
      }

   }

   public Long seekColumn(TableColumn column) {
      return this.seekColumn(column.getName());
   }

   public Long seekColumn(String column) {
      Long position = null;
      Iterator var3 = this.columns.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         if (((TableColumn)entry.getValue()).getName().equals(column)) {
            position = (Long)entry.getKey();
            break;
         }
      }

      return position;
   }

   public TableColumn seekLobColumn(BigDecimal object) {
      TableColumn column = null;
      Iterator var3 = this.columns.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         if (object.equals(((TableColumn)entry.getValue()).getObject())) {
            column = (TableColumn)entry.getValue();
            break;
         }
      }

      return column;
   }

   public void sequence() {
      Map sequencedColumns = new LinkedHashMap();
      AtomicLong sequencedColumnPosition = new AtomicLong(0L);
      this.getColumns().forEach((position, column) -> {
         LogVault.trace((String)"Columns sequencing in first phase column < {} > at position {}", (Object)column, (Object)(sequencedColumnPosition.get() + 1L));
         TableColumn sequencedColumn = new TableColumn(column);
         sequencedColumn.setId(sequencedColumnPosition.incrementAndGet());
         sequencedColumns.put(sequencedColumn.getId(), sequencedColumn);
      });
      this.getColumns().clear();
      sequencedColumns.forEach((position, column) -> {
         LogVault.trace((String)"Columns sequencing in second phase column < {} > at position {}", (Object)column, (Object)position);
         this.getColumns().put(position, column);
      });
      Map sequencedPrimaries = new LinkedHashMap();
      AtomicLong sequencedPrimaryPosition = new AtomicLong(0L);
      this.getPrimary().forEach((position, column) -> {
         TablePrimaryKeyColumn sequencedPrimary = new TablePrimaryKeyColumn(column);
         sequencedPrimary.setPosition(sequencedPrimaryPosition.incrementAndGet());
         sequencedPrimaries.put(sequencedPrimary.getPosition(), sequencedPrimary);
      });
      this.getPrimary().clear();
      sequencedPrimaries.forEach((position, column) -> {
         this.getPrimary().put(position, column);
      });
   }

   public void enrich(OracleCDCOriginRealm realm) {
      Iterator var2 = this.columns.entrySet().iterator();

      Map.Entry primary;
      while(var2.hasNext()) {
         primary = (Map.Entry)var2.next();
         ((TableColumn)primary.getValue()).setMode(ColumnMode.REAL);
         ((TableColumn)primary.getValue()).variety();
      }

      this.columnsBasic.clear();
      this.columnsRich.clear();
      this.primaryBasic.clear();
      this.primaryRich.clear();
      this.columnsNames.clear();
      var2 = this.columns.entrySet().iterator();

      while(var2.hasNext()) {
         primary = (Map.Entry)var2.next();
         this.columnsNames.put(((TableColumn)primary.getValue()).getName(), (TableColumn)primary.getValue());
         this.columnsBasic.put(((TableColumn)primary.getValue()).getName(), new ColumnDescriptionBasic((TableColumn)primary.getValue()));
         this.columnsRich.put(((TableColumn)primary.getValue()).getName(), new ColumnDescriptionRich((TableColumn)primary.getValue()));
      }

      this.primaryNames.clear();
      var2 = this.primary.entrySet().iterator();

      while(var2.hasNext()) {
         primary = (Map.Entry)var2.next();
         if (this.columnsNames.get(((TablePrimaryKeyColumn)primary.getValue()).getName()) == null) {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1108, new Object[]{primary, this});
         }

         this.primaryNames.put(((TablePrimaryKeyColumn)primary.getValue()).getName(), (TablePrimaryKeyColumn)primary.getValue());
         this.primaryBasic.put(((TablePrimaryKeyColumn)primary.getValue()).getName(), new ColumnDescriptionBasic((TableColumn)this.columnsNames.get(((TablePrimaryKeyColumn)primary.getValue()).getName())));
         this.primaryRich.put(((TablePrimaryKeyColumn)primary.getValue()).getName(), new ColumnDescriptionRich((TableColumn)this.columnsNames.get(((TablePrimaryKeyColumn)primary.getValue()).getName())));
      }

      this.rawColumns = new String[this.getColumns().size()];
      this.namedColumns = new String[this.getColumns().size()];
      int i = 0;

      for(Iterator var10 = this.getColumns().entrySet().iterator(); var10.hasNext(); ++i) {
         Map.Entry entry = (Map.Entry)var10.next();
         this.rawColumns[i] = String.format("\"COL %d\"", entry.getKey());
         this.namedColumns[i] = String.format("\"%s\"", ((TableColumn)entry.getValue()).getName());
      }

      try {
         this.jsonColumnsBasic = realm.getJsonEngine().writeValueAsString(this.columnsBasic);
      } catch (IOException var8) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1072, new Object[]{this, var8});
      }

      try {
         this.jsonColumnsRich = realm.getJsonEngine().writeValueAsString(this.columnsRich);
      } catch (IOException var7) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1073, new Object[]{this, var7});
      }

      try {
         this.jsonPrimaryBasic = realm.getJsonEngine().writeValueAsString(this.primaryBasic);
      } catch (IOException var6) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1074, new Object[]{this, var6});
      }

      try {
         this.jsonPrimaryRich = realm.getJsonEngine().writeValueAsString(this.primaryRich);
      } catch (IOException var5) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1075, new Object[]{this, var5});
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.schema, this.name});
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

   @ColumnName("owner")
   public void setSchema(String schema) {
      this.schema = schema;
   }

   public String getName() {
      return this.name;
   }

   @ColumnName("table_name")
   public void setName(String name) {
      this.name = name;
   }

   public Long getObject() {
      return this.object;
   }

   @ColumnName("object_id")
   public void setObject(Long object) {
      this.object = object;
   }

   public Map getColumns() {
      return this.columns;
   }

   public void setColumns(Map columns) {
      this.columns = columns;
   }

   public Map getPrimary() {
      return this.primary;
   }

   public void setPrimary(Map primary) {
      this.primary = primary;
   }

   public Map getColumnsNames() {
      return this.columnsNames;
   }

   public Map getPrimaryNames() {
      return this.primaryNames;
   }

   public Map getColumnsBasic() {
      return this.columnsBasic;
   }

   public Map getColumnsRich() {
      return this.columnsRich;
   }

   public Map getPrimaryBasic() {
      return this.primaryBasic;
   }

   public Map getPrimaryRich() {
      return this.primaryRich;
   }

   public String getJsonColumnsBasic() {
      return this.jsonColumnsBasic;
   }

   public String getJsonColumnsRich() {
      return this.jsonColumnsRich;
   }

   public String getJsonPrimaryBasic() {
      return this.jsonPrimaryBasic;
   }

   public String getJsonPrimaryRich() {
      return this.jsonPrimaryRich;
   }

   public String[] getRawColumns() {
      return this.rawColumns;
   }

   public String[] getNamedColumns() {
      return this.namedColumns;
   }

   public String toCondition(OracleCDCOriginRealm realm, int range) {
      return toCondition(realm, range, this.object);
   }

   public static String toCondition(OracleCDCOriginRealm realm, int range, Long object) {
      String condition = null;
      switch (realm.getConfiguration().tuning.queryStrategy) {
         case TABLE:
         case OBJECT:
            condition = range < 1000 ? String.format("(%d)", object) : String.format("(0, %d)", object);
            return condition;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1135, new Object[]{realm.getConfiguration().tuning.queryStrategy});
      }
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("base", this.base).append("change", this.change).append("instant", this.instant).append("schema", this.schema).append("name", this.name).append("object", this.object).append("rawColumns", Arrays.toString(this.rawColumns)).append("namedColumns", Arrays.toString(this.namedColumns)).toString();
   }
}
