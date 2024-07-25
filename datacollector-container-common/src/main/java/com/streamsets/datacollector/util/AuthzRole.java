package com.streamsets.datacollector.util;

public class AuthzRole {
   public static final String GUEST = "guest";
   public static final String MANAGER = "manager";
   public static final String CREATOR = "creator";
   public static final String ADMIN = "admin";
   public static final String ADMIN_ACTIVATION = "admin-activation";
   public static final String GUEST_REMOTE = "datacollector:guest";
   public static final String MANAGER_REMOTE = "datacollector:manager";
   public static final String CREATOR_REMOTE = "datacollector:creator";
   public static final String ADMIN_REMOTE = "datacollector:admin";
   public static final String DPM_SYSTEM = "dpm-system";
   public static final String[] ALL_ROLES = new String[]{"admin", "creator", "manager", "guest"};

   private AuthzRole() {
   }
}
