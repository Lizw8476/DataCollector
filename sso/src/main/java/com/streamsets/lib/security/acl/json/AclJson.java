package com.streamsets.lib.security.acl.json;

import java.util.ArrayList;
import java.util.List;

public class AclJson {
   private String resourceId;
   private String resourceOwner;
   private long resourceCreatedTime;
   private ResourceTypeJson resourceType;
   private String lastModifiedBy;
   private long lastModifiedOn;
   private List<PermissionJson> permissions = new ArrayList<>();

   public AclJson() {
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

   public ResourceTypeJson getResourceType() {
      return this.resourceType;
   }

   public void setResourceType(ResourceTypeJson resourceType) {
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

   public List<PermissionJson> getPermissions() {
      return this.permissions;
   }

   public void setPermissions(List<PermissionJson> permissions) {
      this.permissions = permissions;
   }
}
