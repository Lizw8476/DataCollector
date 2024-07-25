package com.streamsets.datacollector.execution.snapshot.common;

import com.streamsets.datacollector.execution.SnapshotInfo;

public class SnapshotInfoImpl implements SnapshotInfo {
   private final String id;
   private final String label;
   private final String name;
   private final String rev;
   private final long timestamp;
   private final String user;
   private final boolean inProgress;
   private final long batchNumber;
   private final boolean failureSnapshot;

   public SnapshotInfoImpl(String user, String id, String label, String name, String rev, long timestamp, boolean inProgress, long batchNumber, boolean failureSnapshot) {
      this.id = id;
      this.label = label;
      this.name = name;
      this.rev = rev;
      this.timestamp = timestamp;
      this.user = user;
      this.inProgress = inProgress;
      this.batchNumber = batchNumber;
      this.failureSnapshot = failureSnapshot;
   }

   public String getId() {
      return this.id;
   }

   public String getLabel() {
      return this.label;
   }

   public String getName() {
      return this.name;
   }

   public String getRev() {
      return this.rev;
   }

   public long getTimeStamp() {
      return this.timestamp;
   }

   public String getUser() {
      return this.user;
   }

   public boolean isInProgress() {
      return this.inProgress;
   }

   public long getBatchNumber() {
      return this.batchNumber;
   }

   public boolean isFailureSnapshot() {
      return this.failureSnapshot;
   }
}
