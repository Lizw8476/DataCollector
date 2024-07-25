package com.streamsets.datacollector.antennadoctor.bean;

import org.h2.command.dml.Update;

import java.util.List;

public class AntennaDoctorRepositoryUpdateBean {
   private List<AntennaDoctorRuleBean> updates;
   private List<String> deletes;
   public List<AntennaDoctorRuleBean> getUpdates() {
      return updates;
   }


   public void setUpdates(List updates) {
      this.updates = updates;
   }

   public List<String> getDeletes() {
      return deletes;
   }

   public void setDeletes(List deletes) {
      this.deletes = deletes;
   }
}
