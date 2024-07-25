package com.streamsets.pipeline.stage.origin.s3;

import com.amazonaws.services.s3.model.S3ObjectSummary;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class S3Summary {
   private boolean pendingFiles;
   private List s3ObjectSummaries;

   public S3Summary() {
      this.s3ObjectSummaries = Collections.emptyList();
      this.pendingFiles = false;
   }

   public S3Summary(int arraySize) {
      this.s3ObjectSummaries = new ArrayList(arraySize);
      this.pendingFiles = false;
   }

   public boolean hasPendingFiles() {
      return this.pendingFiles;
   }

   public void setPendingFiles(boolean pendingFiles) {
      this.pendingFiles = pendingFiles;
   }

   public List getS3ObjectSummaries() {
      return this.s3ObjectSummaries;
   }

   public void setS3ObjectSummaries(List s3ObjectSummaries) {
      this.s3ObjectSummaries = s3ObjectSummaries;
   }

   public boolean addObjectSummary(S3ObjectSummary s3ObjectSummary) {
      return this.s3ObjectSummaries.add(s3ObjectSummary);
   }

   public int getNumSummaries() {
      return this.s3ObjectSummaries.size();
   }

   public boolean hasObjectSummaries() {
      return !this.s3ObjectSummaries.isEmpty();
   }
}
