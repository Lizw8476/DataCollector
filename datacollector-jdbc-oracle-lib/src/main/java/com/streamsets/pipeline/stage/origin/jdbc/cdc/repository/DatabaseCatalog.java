package com.streamsets.pipeline.stage.origin.jdbc.cdc.repository;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.OracleCDCOriginDictionary;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.OracleCDCOriginTable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

public class DatabaseCatalog {
   private final DatabaseDictionary dictionary = new DatabaseDictionary();
   private final List condition = new ArrayList();
   private final AtomicReference criteria = new AtomicReference();
   private final AtomicReference clause = new AtomicReference();
   private OracleCDCOriginDictionary snapshot;

   public void cache(OracleCDCOriginRealm realm) {
      this.enrich(realm);
      this.prepare(realm);
   }

   public void prepare(OracleCDCOriginRealm realm) {
      this.condition(realm);
      this.criteria();
      this.clause(realm);
   }

   private void enrich(OracleCDCOriginRealm realm) {
      OracleCDCOriginDictionary newSnapshot = new OracleCDCOriginDictionary();
      newSnapshot.setTimestamp(System.currentTimeMillis());
      newSnapshot.setIdentifier(UUID.randomUUID().toString());
      this.dictionary.collection().forEach((index) -> {
         index.collection().forEach((table) -> {
            table.enrich(realm);
            newSnapshot.getTables().add(new OracleCDCOriginTable(table));
         });
      });
      this.snapshot = newSnapshot;
   }

   private void condition(OracleCDCOriginRealm realm) {
      int items = this.dictionary.collection().size() + this.dictionary.partitions().values().stream().mapToInt(Set::size).sum() + this.dictionary.subpartitions().values().stream().mapToInt(Set::size).sum();
      this.condition.clear();
      List var10000 = (List)this.dictionary.collection().stream().map((index) -> {
         return index.getCurrent().toCondition(realm, items);
      }).collect(Collectors.toCollection(() -> {
         return this.condition;
      }));
      this.dictionary.partitions().forEach((table, partitions) -> {
         partitions.forEach((partition) -> {
            this.condition.add(TableObject.toCondition(realm, items, partition));
         });
      });
      this.dictionary.subpartitions().forEach((table, subpartitions) -> {
         subpartitions.forEach((subpartition) -> {
            this.condition.add(TableObject.toCondition(realm, items, subpartition));
         });
      });
   }

   private void criteria() {
      this.criteria.set(String.join(", ", this.getCondition()));
   }

   private void clause(OracleCDCOriginRealm realm) {
      switch (realm.getConfiguration().tuning.queryStrategy) {
         case TABLE:
         case OBJECT:
            this.clause.set(this.dictionary.collection().size() < 1000 ? "(data_obj#)" : "(0, data_obj#)");
            return;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1107, new Object[]{realm.getConfiguration().tuning.queryStrategy.name()});
      }
   }

   public DatabaseDictionary getDictionary() {
      return this.dictionary;
   }

   public List getCondition() {
      return this.condition;
   }

   public AtomicReference getCriteria() {
      return this.criteria;
   }

   public AtomicReference getClause() {
      return this.clause;
   }

   public OracleCDCOriginDictionary getSnapshot() {
      return this.snapshot;
   }
}
