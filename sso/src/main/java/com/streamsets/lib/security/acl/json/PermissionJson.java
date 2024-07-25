package com.streamsets.lib.security.acl.json;

import java.util.ArrayList;
import java.util.List;

public class PermissionJson {
   private String subjectId;
   private SubjectTypeJson subjectType;
   private String lastModifiedBy;
   private long lastModifiedOn;
   private List<ActionJson> actions = new ArrayList();

   public String getSubjectId() {
      return this.subjectId;
   }

   public void setSubjectId(String subjectId) {
      this.subjectId = subjectId;
   }

   public SubjectTypeJson getSubjectType() {
      return this.subjectType;
   }

   public void setSubjectType(SubjectTypeJson subjectType) {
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

   public List<ActionJson> getActions() {
      return this.actions;
   }

   public void setActions(List<ActionJson> actions) {
      this.actions = actions;
   }
}
