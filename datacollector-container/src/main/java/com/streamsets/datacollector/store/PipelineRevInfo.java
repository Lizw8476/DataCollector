package com.streamsets.datacollector.store;

import java.util.Date;

public class PipelineRevInfo {
   private final Date date;
   private final String user;
   private final String rev;
   private final String tag;
   private final String description;
   private final boolean valid;

   public PipelineRevInfo(PipelineInfo info) {
      this.date = info.getLastModified();
      this.user = info.getLastModifier();
      this.rev = info.getLastRev();
      this.tag = null;
      this.description = null;
      this.valid = info.isValid();
   }

   public PipelineRevInfo(Date date, String user, String rev, String tag, String description, boolean valid) {
      this.date = date;
      this.user = user;
      this.rev = rev;
      this.tag = tag;
      this.description = description;
      this.valid = valid;
   }

   public Date getDate() {
      return this.date;
   }

   public String getUser() {
      return this.user;
   }

   public String getRev() {
      return this.rev;
   }

   public String getTag() {
      return this.tag;
   }

   public String getDescription() {
      return this.description;
   }

   public boolean isValid() {
      return this.valid;
   }
}
