package com.streamsets.pipeline.stage.origin.jdbc.cdc.repository;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.TableObjectIndex;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableIdentifier;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TablePartition;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableSubPartition;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class DatabaseDictionary {
   private final TreeMap dictionary = new TreeMap();
   private final Map partitions = new HashMap();
   private final Map subpartitions = new HashMap();
   private final Map mapping = new HashMap();

   public TableObject insert(TableObject criteria) {
      TableObject table = null;
      TableObjectIndex index = this.retrieveIndex(criteria);
      if (index == null) {
         table = new TableObject(criteria);
         this.dictionary.put(criteria.getObject(), new TableObjectIndex(table));
      } else {
         table = this.retrieveExactTable(criteria);
         if (table == null) {
            table = new TableObject(criteria);
            index.put(table);
         }
      }

      return table;
   }

   public TableObject upsert(TableObject criteria) {
      TableObject table = null;
      table = new TableObject(criteria);
      TableObjectIndex index = this.retrieveIndex(criteria);
      if (index == null) {
         this.dictionary.put(criteria.getObject(), new TableObjectIndex(table));
      } else {
         index.put(table);
      }

      return table;
   }

   public TableObject retrieveExactTable(TableObject criteria) {
      if (criteria.getChange() == null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1106, new Object[]{criteria});
      } else {
         return this.retrieveExactTable(criteria.getObject(), criteria.getChange());
      }
   }

   public TableObject retrieveExactTable(Long object, Long change) {
      if (change == null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1106, (Object[])null);
      } else {
         TableObject table = null;
         TableObjectIndex index = this.retrieveIndex(object);
         if (index != null) {
            table = index.exact(change);
         }

         return table;
      }
   }

   public TableObject retrieveClosestTable(TableObject criteria) {
      if (criteria.getChange() == null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1106, new Object[]{criteria});
      } else {
         return this.retrieveClosestTable(criteria.getObject(), criteria.getChange());
      }
   }

   public TableObject retrieveClosestTable(Long object, Long change) {
      if (change == null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1106, (Object[])null);
      } else {
         TableObject table = null;
         TableObjectIndex index = this.retrieveIndex(object);
         if (index != null) {
            table = index.closest(change);
         }

         return table;
      }
   }

   public TableObjectIndex retrieveIndex(TableObject criteria) {
      if (criteria.getObject() == null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1105, new Object[]{criteria});
      } else {
         return this.retrieveIndex(criteria.getObject());
      }
   }

   public TableObjectIndex retrieveIndex(Long object) {
      if (object == null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1105, (Object[])null);
      } else {
         return (TableObjectIndex)this.dictionary.get(object);
      }
   }

   public void insertPartition(TablePartition partition) {
      TableIdentifier identifier = new TableIdentifier(partition);
      this.partitions.putIfAbsent(identifier, new HashSet());
      ((Set)this.partitions.get(identifier)).add(partition.getPartitionObject());
      this.mapping.put(BigDecimal.valueOf(partition.getPartitionObject()), BigDecimal.valueOf(partition.getTableObject()));
   }

   public void insertSubPartition(TableSubPartition subpartition) {
      TableIdentifier identifier = new TableIdentifier(subpartition);
      this.subpartitions.putIfAbsent(identifier, new HashSet());
      ((Set)this.subpartitions.get(identifier)).add(subpartition.getSubpartitionObject());
      this.mapping.put(BigDecimal.valueOf(subpartition.getSubpartitionObject()), BigDecimal.valueOf(subpartition.getTableObject()));
   }

   public Collection collection() {
      return this.dictionary.values();
   }

   public Map partitions() {
      return this.partitions;
   }

   public Map subpartitions() {
      return this.subpartitions;
   }

   public Map getMapping() {
      return this.mapping;
   }

   public long size() {
      return (long)this.dictionary.size();
   }

   public boolean isEmpty() {
      return this.dictionary.size() == 0;
   }
}
