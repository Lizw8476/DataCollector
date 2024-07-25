package com.streamsets.lib.security.acl.dto;

import java.util.ArrayList;
import java.util.List;

public class Acl {
   private String resourceId;
   private String resourceOwner;
   private long resourceCreatedTime;
   private ResourceType resourceType;
   private String lastModifiedBy;
   private long lastModifiedOn;
   private List<Permission> permissions;

   public Acl(String resourceId, String resourceOwner, long resourceCreatedTime, ResourceType resourceType, String lastModifiedBy, long lastModifiedOn, List permissions) {
      this.resourceId = resourceId;
      this.resourceOwner = resourceOwner;
      this.resourceType = resourceType;
      this.resourceCreatedTime = resourceCreatedTime;
      this.lastModifiedBy = lastModifiedBy;
      this.lastModifiedOn = lastModifiedOn;
      this.permissions = permissions;
   }

   public Acl() {
      this.permissions = new ArrayList();
   }

   public String getResourceId() {
      return this.resourceId;
   }

   public void setResourceId(String resourceId) {
      this.resourceId = resourceId;
   }

   public String getResourceOwner() {
      return this.resourceOwner;
   }

   public void setResourceOwner(String resourceOwner) {
      this.resourceOwner = resourceOwner;
   }

   public long getResourceCreatedTime() {
      return this.resourceCreatedTime;
   }

   public void setResourceCreatedTime(long resourceCreatedTime) {
      this.resourceCreatedTime = resourceCreatedTime;
   }

   public ResourceType getResourceType() {
      return this.resourceType;
   }

   public void setResourceType(ResourceType resourceType) {
      this.resourceType = resourceType;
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

   public List<Permission> getPermissions() {
      return this.permissions;
   }

   public void setPermissions(List<Permission> permissions) {
      this.permissions = permissions;
   }
}
