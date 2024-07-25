package com.streamsets.lib.security.acl.dto;

import java.util.ArrayList;
import java.util.List;

public class Permission {
   private String subjectId;
   private SubjectType subjectType;
   private String lastModifiedBy;
   private long lastModifiedOn;
   private List<Action> actions;

   public Permission(String subjectId, SubjectType subjectType, String lastModifiedBy, long lastModifiedOn, List actions) {
      this.subjectId = subjectId;
      this.subjectType = subjectType;
      this.lastModifiedBy = lastModifiedBy;
      this.lastModifiedOn = lastModifiedOn;
      this.actions = actions;
   }

   public Permission() {
      this.actions = new ArrayList();
   }

   public String getSubjectId() {
      return this.subjectId;
   }

   public void setSubjectId(String subjectId) {
      this.subjectId = subjectId;
   }

   public SubjectType getSubjectType() {
      return this.subjectType;
   }

   public void setSubjectType(SubjectType subjectType) {
      this.subjectType = subjectType;
   }

   public String getLastModifiedBy() {
      return this.lastModifiedBy;
   }

   public void setLastModifiedBy(String lastModifiedBy) {
      this.lastModifiedBy = lastModifiedBy;
   }

   public long getLastModifiedOn() {
      return this.lastModifiedOn;
   }

   public void setLastModifiedOn(long lastModifiedOn) {
      this.lastModifiedOn = lastModifiedOn;
   }

   public List<Action> getActions() {
      return this.actions;
   }

   public void setActions(List<Action> actions) {
      this.actions = actions;
   }
}
