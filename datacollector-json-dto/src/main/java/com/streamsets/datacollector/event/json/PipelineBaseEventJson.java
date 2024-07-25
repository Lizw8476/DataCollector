package com.streamsets.datacollector.event.json;

public abstract class PipelineBaseEventJson implements EventJson {
   private String name;
   private String rev;
   private String user;

   public void setName(String name) {
      this.name = name;
   }

   public void setRev(String rev) {
      this.rev = rev;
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

   public String getUser() {
      return this.user;
   }
}
