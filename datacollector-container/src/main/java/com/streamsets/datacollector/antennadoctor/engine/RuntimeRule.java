package com.streamsets.datacollector.antennadoctor.engine;

import com.streamsets.datacollector.antennadoctor.bean.AntennaDoctorRuleBean;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class RuntimeRule {
   private final String uuid;
   private final AntennaDoctorRuleBean.Entity entity;
   private final List conditions;
   private final String summary;
   private final String description;
   private final Map startingContext;

   public RuntimeRule(AntennaDoctorRuleBean ruleBean, Map startingContext) {
      this.uuid = ruleBean.getUuid();
      this.entity = ruleBean.getEntity();
      this.conditions = Collections.unmodifiableList(ruleBean.getConditions());
      this.summary = ruleBean.getMessage().getSummary();
      this.description = String.join("\n", ruleBean.getMessage().getDescription());
      this.startingContext = Collections.unmodifiableMap(startingContext);
   }

   public String getUuid() {
      return this.uuid;
   }

   public AntennaDoctorRuleBean.Entity getEntity() {
      return this.entity;
   }

   public List getConditions() {
      return this.conditions;
   }

   public String getSummary() {
      return this.summary;
   }

   public String getDescription() {
      return this.description;
   }

   public Map getStartingContext() {
      return this.startingContext;
   }
}
