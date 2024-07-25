package com.streamsets.pipeline;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SdcClusterOffsetHelper {
   private static final Logger LOG = LoggerFactory.getLogger(SdcClusterOffsetHelper.class);
   private static final String SDC_STREAMING_OFFSET_FILE = "offset.json";
   private static final String SDC_STREAMING_BACKUP_OFFSET_FILE = "backup_offset.json";
   private static final String SDC_STREAMING_OFFSET_MARKER_FILE = "offset_marker";
   private static final String SDC_STREAMING_OFFSET_VERSION = "1";
   private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
   private static final String CANNOT_RENAME_FROM_TO_TEMPLATE = "Cannot rename from {} to {}";
   private final Path checkPointFilePath;
   private final Path backupCheckPointFilePath;
   private final Path checkPointMarkerFilePath;
   private final FileSystem fs;
   private final long duration;
   private long lastOffsetStoredTime;

   public SdcClusterOffsetHelper(Path checkPointPath, FileSystem fs, long duration) {
      this.fs = fs;
      this.duration = duration;
      this.lastOffsetStoredTime = -1L;
      this.checkPointFilePath = new Path(checkPointPath, "offset.json");
      this.backupCheckPointFilePath = new Path(checkPointPath, "backup_offset.json");
      this.checkPointMarkerFilePath = new Path(checkPointPath, "offset_marker");
      LOG.info("SDC Checkpoint File Path : {}", checkPointPath.toString());
   }

   public boolean isSDCCheckPointing() {
      try {
         return this.fs.exists(this.checkPointFilePath) || this.fs.exists(this.backupCheckPointFilePath);
      } catch (IOException var2) {
         LOG.error("Error doing isSDCCheckPointing", var2);
         throw new RuntimeException(Utils.format("Error checking exists on hdfs path: {}. Reason: {}", this.checkPointFilePath.toString(), var2.toString()), var2);
      }
   }

   private boolean canCheckPoint() {
      long currentTime = System.currentTimeMillis();
      return this.lastOffsetStoredTime < 0L || this.duration < 0L || currentTime - this.lastOffsetStoredTime >= this.duration;
   }

   private void writeOffsetsToMainOffsetFile(Map partitionToOffsetMap) throws IOException {
      LOG.info("Saving the following offset {} to {}", partitionToOffsetMap, this.checkPointFilePath);
      OutputStream os = this.fs.create(this.checkPointMarkerFilePath, true);
      if (os != null) {
         os.close();
      }

      os = this.fs.create(this.checkPointFilePath, true);

      try {
         OBJECT_MAPPER.writeValue(os, new ClusterSourceOffsetJson(this.serializeKafkaPartitionOffset(partitionToOffsetMap), "1"));
      } catch (Throwable var6) {
         if (os != null) {
            try {
               os.close();
            } catch (Throwable var5) {
               var6.addSuppressed(var5);
            }
         }

         throw var6;
      }

      if (os != null) {
         os.close();
      }

      boolean deleted = this.fs.delete(this.checkPointMarkerFilePath, false);
      LOG.warn("Status {} for Deleting Marker File {}", deleted, this.checkPointMarkerFilePath);
      this.lastOffsetStoredTime = System.currentTimeMillis();
   }

   public void saveOffsets(Map partitionToOffsetMap) {
      if (this.canCheckPoint()) {
         try {
            if (!this.fs.exists(this.checkPointMarkerFilePath)) {
               if (this.fs.exists(this.backupCheckPointFilePath)) {
                  LOG.info("Deleting the Backup Offset file {} before renaming Main Offset File {} to Backup Offset File {}", new Object[]{this.backupCheckPointFilePath, this.checkPointFilePath, this.backupCheckPointFilePath});
                  boolean deleted = this.fs.delete(this.backupCheckPointFilePath, false);
                  LOG.warn("Status {} for Deleting Backup Offset File {}", deleted, this.backupCheckPointFilePath);
               }

               if (this.fs.exists(this.checkPointFilePath)) {
                  LOG.info("Renaming Main Offset File {} to Backup Offset File {}", this.checkPointFilePath, this.backupCheckPointFilePath);
                  if (!this.fs.rename(this.checkPointFilePath, this.backupCheckPointFilePath)) {
                     throw new IOException(Utils.format("Cannot rename from {} to {}", this.checkPointFilePath, this.backupCheckPointFilePath));
                  }
               }
            }

            this.writeOffsetsToMainOffsetFile(partitionToOffsetMap);
         } catch (IOException var3) {
            LOG.error("Error when serializing partition offset", var3);
            throw new RuntimeException(Utils.format("Error writing offset To to hdfs path: {}. Reason: {}", this.checkPointFilePath.toString(), var3.toString()), var3);
         }
      }

   }

   private Map readClusterOffsetFile(Path checkPointFilePath, int numberOfPartitions) throws IOException {
      if (!this.fs.exists(checkPointFilePath)) {
         throw new IOException(Utils.format("Checkpoint file path {} does not exist", checkPointFilePath));
      } else {
         ClusterSourceOffsetJson clusterSourceOffsetJson = (ClusterSourceOffsetJson)OBJECT_MAPPER.readValue(this.fs.open(checkPointFilePath), ClusterSourceOffsetJson.class);
         String lastSourceOffset = clusterSourceOffsetJson.getOffset();
         if (!StringUtils.isEmpty(lastSourceOffset)) {
            return this.deserializeKafkaPartitionOffset(lastSourceOffset, numberOfPartitions);
         } else {
            throw new IOException("Partition Offset Cannot be empty");
         }
      }
   }

   public Map readOffsets(int numberOfPartitions) {
      Path currentCheckPointFilePath = this.checkPointFilePath;

      try {
         Map offsets;
         if (this.fs.exists(this.checkPointMarkerFilePath)) {
            currentCheckPointFilePath = this.backupCheckPointFilePath;
            LOG.info(Utils.format("Checkpoint marker file present {}, which means the main offset file {} is corrupted", this.checkPointMarkerFilePath, this.checkPointFilePath));
            LOG.info("Trying the backup offset file {}", this.backupCheckPointFilePath);
            offsets = this.readClusterOffsetFile(currentCheckPointFilePath, numberOfPartitions);
            LOG.info("Updating the probably corrupted Main Offset File {} to the offsets from backup file {}", this.checkPointFilePath, this.backupCheckPointFilePath);
            this.writeOffsetsToMainOffsetFile(offsets);
         } else {
            offsets = this.readClusterOffsetFile(currentCheckPointFilePath, numberOfPartitions);
         }

         return offsets;
      } catch (IOException var5) {
         LOG.error("Error when deserializing partition offset from Check Point Path : {}. Reason: ", currentCheckPointFilePath, var5);
         throw new RuntimeException(Utils.format("Error reading offset from hdfs path: {}. Reason: {}", currentCheckPointFilePath.toString(), var5.toString()), var5);
      }
   }

   private String serializeKafkaPartitionOffset(Map partitionsToOffset) throws IOException {
      return OBJECT_MAPPER.writeValueAsString(partitionsToOffset);
   }

   private Map deserializeKafkaPartitionOffset(String partitionOffset, int numberOfPartitions) throws IOException {
      Map partitionToOffsetMap = new HashMap();
      int greatestPartitionFromOffset = -1;
      if (!StringUtils.isEmpty(partitionOffset)) {
         Map deserializedPartitionOffset = (Map)OBJECT_MAPPER.readValue(partitionOffset, Map.class);
         if (deserializedPartitionOffset.isEmpty()) {
            throw new IOException("Partition Offset cannot be empty");
         }

         Utils.checkState(deserializedPartitionOffset.size() <= numberOfPartitions, "More number of partitions found in the offset than the number of partitions for the topic. The topic may have been deleted and recreated with less partitions, please use a new consumer group or delete the checkpoint directory");

         int partition;
         for(Iterator var6 = deserializedPartitionOffset.entrySet().iterator(); var6.hasNext(); greatestPartitionFromOffset = partition > greatestPartitionFromOffset ? partition : greatestPartitionFromOffset) {
            Map.Entry partitionOffsetEntry = (Map.Entry)var6.next();
            partition = Integer.parseInt((String)partitionOffsetEntry.getKey());
            Long offset = Long.parseLong(partitionOffsetEntry.getValue().toString());
            partitionToOffsetMap.put(partition, offset);
         }
      }

      for(int partition = greatestPartitionFromOffset + 1; partition < numberOfPartitions; ++partition) {
         partitionToOffsetMap.put(partition, 0L);
      }

      LOG.info("Starting offsets: {}", partitionToOffsetMap);
      return partitionToOffsetMap;
   }
}
