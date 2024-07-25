package com.streamsets.pipeline.stage.lib.hive.cache;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.lib.hive.Errors;
import com.streamsets.pipeline.stage.lib.hive.HiveQueryExecutor;
import com.streamsets.pipeline.stage.lib.hive.exceptions.HiveStageCheckedException;
import com.streamsets.pipeline.stage.lib.hive.typesupport.HiveTypeInfo;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.commons.lang3.tuple.Pair;

public class TypeInfoCacheSupport implements HMSCacheSupport {
   public TypeInfoCacheLoader newHMSCacheLoader(HiveQueryExecutor executor) {
      return new TypeInfoCacheLoader(executor);
   }

   public class TypeInfoCacheLoader extends HMSCacheSupport.HMSCacheLoader {
      protected TypeInfoCacheLoader(HiveQueryExecutor executor) {
         super(executor);
      }

      protected TypeInfo loadHMSCacheInfo(String qualifiedTableName) throws StageException {
         Pair typeInfo = this.executor.executeDescTableQuery(qualifiedTableName);
         return new TypeInfo((LinkedHashMap)typeInfo.getLeft(), (LinkedHashMap)typeInfo.getRight());
      }
   }

   public static class TypeInfo extends HMSCacheSupport.HMSCacheInfo {
      private LinkedHashMap partitionTypeInfo;

      public TypeInfo(LinkedHashMap columnInfo, LinkedHashMap partitionTypeInfo) {
         super(columnInfo);
         this.partitionTypeInfo = partitionTypeInfo;
      }

      public Map getPartitionTypeInfo() {
         return Collections.unmodifiableMap(this.partitionTypeInfo);
      }

      public LinkedHashMap getColumnTypeInfo() {
         return (LinkedHashMap)this.state;
      }

      public LinkedHashMap getDiff(LinkedHashMap newState) throws StageException {
         LinkedHashMap columnDiff = new LinkedHashMap();
         Iterator var3 = newState.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry entry = (Map.Entry)var3.next();
            String columnName = (String)entry.getKey();
            HiveTypeInfo columnTypeInfo = (HiveTypeInfo)entry.getValue();
            if (!((LinkedHashMap)this.state).containsKey(columnName)) {
               columnDiff.put(columnName, columnTypeInfo);
            } else if (!((HiveTypeInfo)((LinkedHashMap)this.state).get(columnName)).equals(columnTypeInfo)) {
               throw new HiveStageCheckedException(Errors.HIVE_21, new Object[]{columnName, ((HiveTypeInfo)((LinkedHashMap)this.state).get(columnName)).toString(), columnTypeInfo.toString()});
            }
         }

         return columnDiff;
      }

      public void updateState(LinkedHashMap newColumnNameType) {
         ((LinkedHashMap)this.state).putAll(newColumnNameType);
      }
   }
}
