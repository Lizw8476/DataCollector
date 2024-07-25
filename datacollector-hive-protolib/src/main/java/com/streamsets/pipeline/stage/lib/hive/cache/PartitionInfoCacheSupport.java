package com.streamsets.pipeline.stage.lib.hive.cache;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.lib.hive.Errors;
import com.streamsets.pipeline.stage.lib.hive.HiveQueryExecutor;
import com.streamsets.pipeline.stage.lib.hive.exceptions.HiveStageCheckedException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class PartitionInfoCacheSupport implements HMSCacheSupport {
   private static final String LOCATION_NOT_LOADED = "LOCATION_NOT_LOADED";

   public PartitionInfoCacheLoader newHMSCacheLoader(HiveQueryExecutor executor) {
      return new PartitionInfoCacheLoader(executor);
   }

   public class PartitionInfoCacheLoader extends HMSCacheSupport.HMSCacheLoader {
      protected PartitionInfoCacheLoader(HiveQueryExecutor executor) {
         super(executor);
      }

      protected PartitionInfo loadHMSCacheInfo(String qualifiedTableName) throws StageException {
         Set partitionValSet = this.executor.executeShowPartitionsQuery(qualifiedTableName);
         Map partitionValuesToLocationMap = new HashMap();
         Iterator var4 = partitionValSet.iterator();

         while(var4.hasNext()) {
            PartitionValues partitionVals = (PartitionValues)var4.next();
            partitionValuesToLocationMap.put(partitionVals, "LOCATION_NOT_LOADED");
         }

         return new PartitionInfo(partitionValuesToLocationMap, this.executor, qualifiedTableName);
      }
   }

   public static class PartitionInfo extends HMSCacheSupport.HMSCacheInfo {
      private final HiveQueryExecutor hiveQueryExecutor;
      private String qualifiedTableName;
      private Set partitionsToBeRolled = new HashSet();

      public PartitionInfo(Map partitionInfo, HiveQueryExecutor hiveQueryExecutor, String qualfiedTableName) {
         super(partitionInfo);
         this.hiveQueryExecutor = hiveQueryExecutor;
         this.qualifiedTableName = qualfiedTableName;
      }

      public Map getPartitions() {
         return (Map)this.state;
      }

      public void setAllPartitionsToBeRolled() {
         this.partitionsToBeRolled.addAll(((Map)this.state).keySet());
      }

      public boolean shouldRoll(PartitionValues partition) {
         return this.partitionsToBeRolled.remove(partition);
      }

      public Map getDiff(Map newState) throws StageException {
         Map diff = new HashMap();
         Iterator var3 = newState.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry newEntry = (Map.Entry)var3.next();
            PartitionValues partitionVals = (PartitionValues)newEntry.getKey();
            String locationFromTheRecord = (String)newEntry.getValue();
            if (!((Map)this.state).containsKey(partitionVals)) {
               diff.put(partitionVals, locationFromTheRecord);
            } else {
               String fetchedLocationFromHive = (String)((Map)this.state).get(partitionVals);
               if ("LOCATION_NOT_LOADED".equals(fetchedLocationFromHive)) {
                  fetchedLocationFromHive = this.hiveQueryExecutor.executeDescFormattedPartitionAndGetLocation(this.qualifiedTableName, partitionVals.getPartitionValues());
                  ((Map)this.state).put(partitionVals, fetchedLocationFromHive);
               }

               if (!locationFromTheRecord.equals(fetchedLocationFromHive)) {
                  throw new HiveStageCheckedException(Errors.HIVE_31, new Object[]{locationFromTheRecord, fetchedLocationFromHive});
               }
            }
         }

         return diff;
      }

      public void updateState(Map newState) {
         ((Map)this.state).putAll(newState);
      }
   }

   public static class PartitionValues {
      LinkedHashMap partitionValues;

      public PartitionValues(LinkedHashMap partitionValues) {
         this.partitionValues = partitionValues;
      }

      public LinkedHashMap getPartitionValues() {
         return this.partitionValues;
      }

      public boolean equals(Object o) {
         if (this == o) {
            return true;
         } else if (o != null && this.getClass() == o.getClass()) {
            PartitionValues that = (PartitionValues)o;
            return this.partitionValues != null ? this.partitionValues.equals(that.partitionValues) : that.partitionValues == null;
         } else {
            return false;
         }
      }

      public int hashCode() {
         return this.partitionValues != null ? this.partitionValues.hashCode() : 0;
      }
   }
}
