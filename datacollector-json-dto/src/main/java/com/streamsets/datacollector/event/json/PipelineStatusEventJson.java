package com.streamsets.datacollector.event.json;

import com.streamsets.datacollector.config.json.PipelineStatusJson;
import com.streamsets.datacollector.config.json.ValidationStatusJson;
import com.streamsets.lib.security.acl.json.AclJson;
import java.util.Collection;

public class PipelineStatusEventJson implements EventJson {
   private String name;
   private String title;
   private String rev;
   private long timeStamp;
   private PipelineStatusJson pipelineStatus;
   private String message;
   private ValidationStatusJson validationStatus;
   private String issues;
   private boolean isRemote;
   private Collection<WorkerInfoJson> workerInfos;
   private boolean isClusterMode;
   private String offset;
   private int offsetProtocolVersion = 1;
   private AclJson acl;
   private int runnerCount;

   public PipelineStatusJson getPipelineStatus() {
      return this.pipelineStatus;
   }

   public void setPipelineStatus(PipelineStatusJson pipelineStatus) {
      this.pipelineStatus = pipelineStatus;
   }

   public String getMessage() {
      return this.message;
   }

   public void setMessage(String message) {
      this.message = message;
   }

   public ValidationStatusJson getValidationStatus() {
      return this.validationStatus;
   }

   public boolean isRemote() {
      return this.isRemote;
   }

   public void setRemote(boolean isRemote) {
      this.isRemote = isRemote;
   }

   public void setValidationStatus(ValidationStatusJson validationStatus) {
      this.validationStatus = validationStatus;
   }

   public String getIssues() {
      return this.issues;
   }

   public void setIssues(String issues) {
      this.issues = issues;
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public String getTitle() {
      return this.title;
   }

   public void setTitle(String title) {
      this.title = title;
   }

   public String getRev() {
      return this.rev;
   }

   public void setRev(String rev) {
      this.rev = rev;
   }

   public Collection<WorkerInfoJson> getWorkerInfos() {
      return this.workerInfos;
   }

   public void setWorkerInfos(Collection<WorkerInfoJson> workerInfos) {
      this.workerInfos = workerInfos;
   }

   public boolean isClusterMode() {
      return this.isClusterMode;
   }

   public void setClusterMode(boolean clusterMode) {
      this.isClusterMode = clusterMode;
   }

   public String getOffset() {
      return this.offset;
   }

   public void setOffset(String offset) {
      this.offset = offset;
   }

   public AclJson getAcl() {
      return this.acl;
   }

   public void setAcl(AclJson acl) {
      this.acl = acl;
   }

   public int getOffsetProtocolVersion() {
      return this.offsetProtocolVersion;
   }

   public void setOffsetProtocolVersion(int offsetProtocolVersion) {
      this.offsetProtocolVersion = offsetProtocolVersion;
   }

   public int getRunnerCount() {
      return this.runnerCount;
   }

   public void setRunnerCount(int runnerCount) {
      this.runnerCount = runnerCount;
   }

   public long getTimeStamp() {
      return this.timeStamp;
   }

   public void setTimeStamp(long timeStamp) {
      this.timeStamp = timeStamp;
   }
}
