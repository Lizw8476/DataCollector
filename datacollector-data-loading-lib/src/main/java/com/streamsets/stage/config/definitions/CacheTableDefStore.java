package com.streamsets.stage.config.definitions;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.utils.DriftDetector;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import org.jetbrains.annotations.NotNull;

public class CacheTableDefStore implements TableDefStore {
   private final TableDefStore store;
   private final LoadingCache tableDefLoadingCache;

   public CacheTableDefStore(TableDefStore store) {
      this.store = store;
      this.tableDefLoadingCache = this.buildTableDefLoadingCache();
   }

   private LoadingCache buildTableDefLoadingCache() {
      return CacheBuilder.newBuilder().maximumSize(5000L).build(new CacheLoader<String, TableDef>() {
         public TableDef load(@NotNull String key) {
            return CacheTableDefStore.this.getStore().get(key);
         }
      });
   }

   protected TableDefStore getStore() {
      return this.store;
   }

   public boolean upperCaseSchema() {
      return this.store.upperCaseSchema();
   }

   public String getDatabase() {
      return this.getStore().getDatabase();
   }

   public String getSchema() {
      return this.getStore().getSchema();
   }

   public TableDef get(String table) throws StageException {
      try {
         return (TableDef)this.tableDefLoadingCache.get(SqlSchemaUtils.getEntityName(table, this.upperCaseSchema()));
      } catch (Exception var3) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_20, new Object[]{table, var3});
      }
   }

   public TableDef queryDriftChanges(TableDef tableDef, DriftDetector.DriftResult result) throws StageException {
      synchronized(this) {
         TableDef modifiedTableDef = this.getStore().queryDriftChanges(tableDef, result);
         this.tableDefLoadingCache.put(SqlSchemaUtils.getEntityName(modifiedTableDef.getName(), this.upperCaseSchema()), modifiedTableDef);
         return modifiedTableDef;
      }
   }
}
