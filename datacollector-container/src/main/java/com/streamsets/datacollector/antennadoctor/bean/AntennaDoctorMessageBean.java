package com.streamsets.datacollector.antennadoctor.bean;

import java.util.List;

public class AntennaDoctorMessageBean {
   private String summary;
   private List description;

   public String getSummary() {
      return this.summary;
   }

   public void setSummary(String summary) {
      this.summary = summary;
   }

   public List getDescription() {
      return this.description;
   }

   public void setDescription(List description) {
      this.description = description;
   }
}
