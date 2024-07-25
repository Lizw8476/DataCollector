package com.streamsets.pipeline.lib.datawarehouse.sql.table.store;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.TableDef;
import java.util.List;
import org.jetbrains.annotations.NotNull;

public class CacheTableDefStore implements TableDefStore {
   private final TableDefStore store;
   private final LoadingCache tableDefLoadingCache;

   public CacheTableDefStore(TableDefStore store) {
      this.store = store;
      this.tableDefLoadingCache = this.buildTableDefLoadingCache();
   }

   private LoadingCache buildTableDefLoadingCache() {
      return CacheBuilder.newBuilder().maximumSize(5000L).build(new CacheLoader() {
         public TableDef load(@NotNull String key) throws Exception {
            return CacheTableDefStore.this.getStore().get(key);
         }
      });
   }

   protected TableDefStore getStore() {
      return this.store;
   }

   public String getDatabase() {
      return this.getStore().getDatabase();
   }

   public String getSchema() {
      return this.getStore().getSchema();
   }

   public TableDef get(String table) throws StageException {
      try {
         return (TableDef)this.tableDefLoadingCache.get(table);
      } catch (Exception var3) {
         throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_35, new Object[]{table, var3});
      }
   }

   public void createTable(TableDef tableDef) {
      this.getStore().createTable(tableDef);
   }

   public TableDef addColumns(TableDef tableDef, List columnDefs, List primaryKeys, Record record) throws StageException {
      synchronized(this) {
         TableDef modifiedTableDef = this.getStore().addColumns(tableDef, columnDefs, primaryKeys, record);
         this.tableDefLoadingCache.put(modifiedTableDef.getFullTableName(), modifiedTableDef);
         return modifiedTableDef;
      }
   }
}
