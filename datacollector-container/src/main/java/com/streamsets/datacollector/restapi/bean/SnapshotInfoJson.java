package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.execution.SnapshotInfo;
import com.streamsets.datacollector.execution.snapshot.common.SnapshotInfoImpl;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class SnapshotInfoJson {
   private final SnapshotInfo snapshotInfo;

   @JsonCreator
   public SnapshotInfoJson(@JsonProperty("user") String user, @JsonProperty("id") String id, @JsonProperty("label") String label, @JsonProperty("name") String name, @JsonProperty("rev") String rev, @JsonProperty("timeStamp") long timeStamp, @JsonProperty("inProgress") boolean inProgress, @JsonProperty("batchNumber") long batchNumber, @JsonProperty("failureSnapshot") boolean failureSnapshot) {
      this.snapshotInfo = new SnapshotInfoImpl(user, id, label, name, rev, timeStamp, inProgress, batchNumber, failureSnapshot);
   }

   public SnapshotInfoJson(SnapshotInfo snapshotInfo) {
      this.snapshotInfo = snapshotInfo;
   }

   public String getId() {
      return this.snapshotInfo.getId();
   }

   public String getLabel() {
      return this.snapshotInfo.getLabel();
   }

   public String getName() {
      return this.snapshotInfo.getName();
   }

   public String getRev() {
      return this.snapshotInfo.getRev();
   }

   public long getTimeStamp() {
      return this.snapshotInfo.getTimeStamp();
   }

   public String getUser() {
      return this.snapshotInfo.getUser();
   }

   public boolean isInProgress() {
      return this.snapshotInfo.isInProgress();
   }

   public long getBatchNumber() {
      return this.snapshotInfo.getBatchNumber();
   }

   public boolean isFailureSnapshot() {
      return this.snapshotInfo.isFailureSnapshot();
   }

   @JsonIgnore
   public SnapshotInfo getSnapshotInfo() {
      return this.snapshotInfo;
   }
}
