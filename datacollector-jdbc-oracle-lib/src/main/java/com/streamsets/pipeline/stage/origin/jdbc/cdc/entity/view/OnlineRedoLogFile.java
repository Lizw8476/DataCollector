package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view;

import java.math.BigDecimal;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class OnlineRedoLogFile {
   private BigDecimal group;
   private String status;
   private String type;
   private String member;
   private Boolean recovery;
   private String container;

   public BigDecimal getGroup() {
      return this.group;
   }

   public void setGroup(BigDecimal group) {
      this.group = group;
   }

   public String getStatus() {
      return this.status;
   }

   public void setStatus(String status) {
      this.status = status;
   }

   public String getType() {
      return this.type;
   }

   public void setType(String type) {
      this.type = type;
   }

   public String getMember() {
      return this.member;
   }

   public void setMember(String member) {
      this.member = member;
   }

   public Boolean getRecovery() {
      return this.recovery;
   }

   public void setRecovery(Boolean recovery) {
      this.recovery = recovery;
   }

   public String getContainer() {
      return this.container;
   }

   public void setContainer(String container) {
      this.container = container;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("group", this.group).append("status", this.status).append("type", this.type).append("member", this.member).append("recovery", this.recovery).append("container", this.container).toString();
   }
}
