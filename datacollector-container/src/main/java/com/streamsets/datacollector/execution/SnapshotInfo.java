package com.streamsets.datacollector.execution;

public interface SnapshotInfo {
   String getId();

   String getLabel();

   String getName();

   String getRev();

   long getTimeStamp();

   String getUser();

   boolean isInProgress();

   long getBatchNumber();

   boolean isFailureSnapshot();
}
