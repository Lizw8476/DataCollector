package com.streamsets.datacollector.antennadoctor.bean;

import java.util.Collections;
import java.util.List;

public class AntennaDoctorRuleBean {
   private String uuid;
   private List preconditions;
   private Entity entity;
   private List conditions;
   private List startingContext;
   private AntennaDoctorMessageBean message;

   public String getUuid() {
      return this.uuid;
   }

   public void setUuid(String uuid) {
      this.uuid = uuid;
   }

   public List getPreconditions() {
      return this.preconditions;
   }

   public void setPreconditions(List preconditions) {
      this.preconditions = preconditions;
   }

   public Entity getEntity() {
      return this.entity;
   }

   public void setEntity(Entity entity) {
      this.entity = entity;
   }

   public List getConditions() {
      return this.conditions;
   }

   public void setConditions(List conditions) {
      this.conditions = conditions;
   }

   public AntennaDoctorMessageBean getMessage() {
      return this.message;
   }

   public void setMessage(AntennaDoctorMessageBean message) {
      this.message = message;
   }

   public List getStartingContext() {
      return this.startingContext == null ? Collections.emptyList() : this.startingContext;
   }

   public void setStartingContext(List startingContext) {
      this.startingContext = startingContext;
   }

   public static enum Entity {
      REST,
      STAGE,
      VALIDATION;

      public boolean isOneOf(Entity... entities) {
         if (entities == null) {
            return false;
         } else {
            Entity[] var2 = entities;
            int var3 = entities.length;

            for(int var4 = 0; var4 < var3; ++var4) {
               Entity t = var2[var4];
               if (this == t) {
                  return true;
               }
            }

            return false;
         }
      }

      // $FF: synthetic method
      private static Entity[] $values() {
         return new Entity[]{REST, STAGE, VALIDATION};
      }
   }
}
