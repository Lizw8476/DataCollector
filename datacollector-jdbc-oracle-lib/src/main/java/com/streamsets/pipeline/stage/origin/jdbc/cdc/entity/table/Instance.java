package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.jdbi.v3.core.mapper.reflect.ColumnName;

public class Instance {
   private BigDecimal instanceNumber;
   private String instanceName;
   private String hostName;
   private String version;
   private LocalDateTime startupTime;
   private String status;
   private Boolean parallel;
   private BigDecimal thread;
   private String archiver;
   private String logSwitchWait;
   private String logins;
   private Boolean shutdownPending;
   private String databaseStatus;
   private String instanceRole;
   private String activeState;
   private Boolean blocked;

   public int hashCode() {
      return super.hashCode();
   }

   public boolean equals(Object that) {
      if (this == that) {
         return true;
      } else if (that != null && this.getClass() == that.getClass()) {
         Instance instance = (Instance)that;
         return Objects.equals(this.getThread(), instance.getThread());
      } else {
         return false;
      }
   }

   public BigDecimal getInstanceNumber() {
      return this.instanceNumber;
   }

   public void setInstanceNumber(BigDecimal instanceNumber) {
      this.instanceNumber = instanceNumber;
   }

   public String getInstanceName() {
      return this.instanceName;
   }

   public void setInstanceName(String instanceName) {
      this.instanceName = instanceName;
   }

   public String getHostName() {
      return this.hostName;
   }

   public void setHostName(String hostName) {
      this.hostName = hostName;
   }

   public String getVersion() {
      return this.version;
   }

   public void setVersion(String version) {
      this.version = version;
   }

   public LocalDateTime getStartupTime() {
      return this.startupTime;
   }

   public void setStartupTime(LocalDateTime startupTime) {
      this.startupTime = startupTime;
   }

   public String getStatus() {
      return this.status;
   }

   public void setStatus(String status) {
      this.status = status;
   }

   public Boolean getParallel() {
      return this.parallel;
   }

   public void setParallel(Boolean parallel) {
      this.parallel = parallel;
   }

   public BigDecimal getThread() {
      return this.thread;
   }

   @ColumnName("thread#")
   public void setThread(BigDecimal thread) {
      this.thread = thread;
   }

   public String getArchiver() {
      return this.archiver;
   }

   public void setArchiver(String archiver) {
      this.archiver = archiver;
   }

   public String getLogSwitchWait() {
      return this.logSwitchWait;
   }

   public void setLogSwitchWait(String logSwitchWait) {
      this.logSwitchWait = logSwitchWait;
   }

   public String getLogins() {
      return this.logins;
   }

   public void setLogins(String logins) {
      this.logins = logins;
   }

   public Boolean getShutdownPending() {
      return this.shutdownPending;
   }

   public void setShutdownPending(Boolean shutdownPending) {
      this.shutdownPending = shutdownPending;
   }

   public String getDatabaseStatus() {
      return this.databaseStatus;
   }

   public void setDatabaseStatus(String databaseStatus) {
      this.databaseStatus = databaseStatus;
   }

   public String getInstanceRole() {
      return this.instanceRole;
   }

   public void setInstanceRole(String instanceRole) {
      this.instanceRole = instanceRole;
   }

   public String getActiveState() {
      return this.activeState;
   }

   public void setActiveState(String activeState) {
      this.activeState = activeState;
   }

   public Boolean getBlocked() {
      return this.blocked;
   }

   public void setBlocked(Boolean blocked) {
      this.blocked = blocked;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("instanceNumber", this.instanceNumber).append("instanceName", this.instanceName).append("hostName", this.hostName).append("version", this.version).append("startupTime", this.startupTime).append("status", this.status).append("parallel", this.parallel).append("thread", this.thread).append("archiver", this.archiver).append("logSwitchWait", this.logSwitchWait).append("logins", this.logins).append("shutdownPending", this.shutdownPending).append("databaseStatus", this.databaseStatus).append("instanceRole", this.instanceRole).append("activeState", this.activeState).append("blocked", this.blocked).toString();
   }
}
