package com.streamsets.datacollector.event.handler.remote;

import com.streamsets.datacollector.config.dto.ValidationStatus;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.validation.Issues;
import com.streamsets.lib.security.acl.dto.Acl;
import java.util.Collection;

public class PipelineAndValidationStatus {
   private final String name;
   private final String title;
   private final String rev;
   private final long timeStamp;
   private final PipelineStatus pipelineStatus;
   private final boolean isRemote;
   private ValidationStatus validationStatus;
   private Issues issues;
   private String message;
   private Collection workerInfos;
   private boolean isClusterMode;
   private String offset;
   private Acl acl;
   private int runnerCount;

   public PipelineAndValidationStatus(String name, String title, String rev, long timeStamp, boolean isRemote, PipelineStatus pipelineStatus, String message, Collection workerInfos, boolean isClusterMode, String offset, Acl acl, int runnerCount) {
      this.name = name;
      this.title = title;
      this.rev = rev;
      this.isRemote = isRemote;
      this.pipelineStatus = pipelineStatus;
      this.message = message;
      this.workerInfos = workerInfos;
      this.isClusterMode = isClusterMode;
      this.offset = offset;
      this.acl = acl;
      this.runnerCount = runnerCount;
      this.timeStamp = timeStamp;
   }

   public void setValidationStatus(ValidationStatus validationStatus) {
      this.validationStatus = validationStatus;
   }

   public void setIssues(Issues issues) {
      this.issues = issues;
   }

   public void setMessage(String message) {
      this.message = message;
   }

   public ValidationStatus getValidationStatus() {
      return this.validationStatus;
   }

   public Collection getWorkerInfos() {
      return this.workerInfos;
   }

   public Issues getIssues() {
      return this.issues;
   }

   public String getMessage() {
      return this.message;
   }

   public String getName() {
      return this.name;
   }

   public String getTitle() {
      return this.title;
   }

   public String getRev() {
      return this.rev;
   }

   public PipelineStatus getPipelineStatus() {
      return this.pipelineStatus;
   }

   public boolean isRemote() {
      return this.isRemote;
   }

   public boolean isClusterMode() {
      return this.isClusterMode;
   }

   public String getOffset() {
      return this.offset;
   }

   public Acl getAcl() {
      return this.acl;
   }

   public int getRunnerCount() {
      return this.runnerCount;
   }

   public long getTimeStamp() {
      return this.timeStamp;
   }
}
