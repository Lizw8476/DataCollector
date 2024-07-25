package com.streamsets.datacollector.event.dto;

public abstract class PipelineBaseEvent implements Event {
   private String name;
   private String rev;
   private String user;

   public PipelineBaseEvent() {
   }

   public PipelineBaseEvent(String name, String rev, String user) {
      this.name = name;
      this.rev = rev;
      this.user = user;
   }

   public String getUser() {
      return this.user;
   }

   public void setUser(String user) {
      this.user = user;
   }

   public String getName() {
      return this.name;
   }

   public String getRev() {
      return this.rev;
   }

   public void setName(String name) {
      this.name = name;
   }

   public void setRev(String rev) {
      this.rev = rev;
   }
}
