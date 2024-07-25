package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

public class TableObjectIndex {
   private TableObject current;
   private final TreeMap versions = new TreeMap();

   public TableObjectIndex(TableObject current) {
      this.current = current;
      this.versions.put(current.getChange(), current);
   }

   public void put(TableObject table) {
      this.versions.put(table.getChange(), table);
      if (table.getChange() >= this.current.getChange()) {
         this.current = table;
      }

   }

   public TableObject exact(Long change) {
      TableObject table = (TableObject)this.versions.get(change);
      return table;
   }

   public TableObject closest(Long change) {
      Map.Entry entry = this.versions.floorEntry(change);
      return entry == null ? null : (TableObject)entry.getValue();
   }

   public Collection collection() {
      return this.versions.values();
   }

   public TableObject getCurrent() {
      return this.current;
   }

   public void setCurrent(TableObject current) {
      this.current = current;
   }
}
