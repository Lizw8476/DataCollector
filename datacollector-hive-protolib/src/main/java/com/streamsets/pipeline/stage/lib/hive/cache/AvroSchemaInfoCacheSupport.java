package com.streamsets.pipeline.stage.lib.hive.cache;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.lib.hive.Errors;
import com.streamsets.pipeline.stage.lib.hive.HiveQueryExecutor;

public class AvroSchemaInfoCacheSupport implements HMSCacheSupport {
   public AvroSchemaInfoCacheLoader newHMSCacheLoader(HiveQueryExecutor executor) {
      return new AvroSchemaInfoCacheLoader(executor);
   }

   public class AvroSchemaInfoCacheLoader extends HMSCacheSupport.HMSCacheLoader {
      protected AvroSchemaInfoCacheLoader(HiveQueryExecutor executor) {
         super(executor);
      }

      protected AvroSchemaInfo loadHMSCacheInfo(String qualifiedTableName) throws StageException {
         throw new StageException(Errors.HIVE_01, new Object[]{"Invalid operation"});
      }
   }

   public static class AvroSchemaInfo extends HMSCacheSupport.HMSCacheInfo {
      public AvroSchemaInfo(String schema) {
         super(schema);
      }

      public String getDiff(String newState) throws StageException {
         throw new StageException(Errors.HIVE_01, new Object[]{newState, "Invalid operation"});
      }

      public void updateState(String newSchema) {
         this.state = newSchema;
      }

      public final String getSchema() {
         return (String)this.state;
      }
   }
}
