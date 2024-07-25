package com.streamsets.datacollector.callback;

import java.util.Objects;

public class CallbackInfo implements Comparable<CallbackInfo> {
   private final String sdcClusterToken;
   private final String sdcSlaveToken;
   private final String sdcURL;
   private final String adminToken;
   private final String creatorToken;
   private final String managerToken;
   private final String guestToken;
   private final CallbackObjectType callbackObjectType;
   private final String callbackObject;
   private final CallbackInfoHelper callbackInfoHelper;
   private final String name;
   private final String rev;
   private final String user;
   private final String slaveSdcId;

   public CallbackInfo(String user, String name, String rev, String sdcClusterToken, String sdcSlaveToken, String sdcURL, String adminToken, String creatorToken, String managerToken, String guestToken, CallbackObjectType callbackObjectType, String callbackObject, String slaveSdcId) {
      this.name = name;
      this.rev = rev;
      this.user = user;
      this.sdcClusterToken = sdcClusterToken;
      this.sdcSlaveToken = sdcSlaveToken;
      this.sdcURL = sdcURL;
      this.adminToken = adminToken;
      this.creatorToken = creatorToken;
      this.managerToken = managerToken;
      this.guestToken = guestToken;
      this.callbackObjectType = callbackObjectType;
      this.callbackObject = callbackObject;
      this.slaveSdcId = slaveSdcId;
      this.callbackInfoHelper = new CallbackInfoHelper(this);
   }

   public String getSdcClusterToken() {
      return this.sdcClusterToken;
   }

   public String getSdcSlaveToken() {
      return this.sdcSlaveToken;
   }

   public String getSdcURL() {
      return this.sdcURL;
   }

   public String getAdminToken() {
      return this.adminToken;
   }

   public String getManagerToken() {
      return this.managerToken;
   }

   public String getGuestToken() {
      return this.guestToken;
   }

   public String getCreatorToken() {
      return this.creatorToken;
   }

   public CallbackObjectType getCallbackObjectType() {
      return this.callbackObjectType;
   }

   public String getCallbackObject() {
      return this.callbackObject;
   }

   public CallbackInfoHelper getCallbackInfoHelper() {
      return this.callbackInfoHelper;
   }

   public String getName() {
      return this.name;
   }

   public String getUser() {
      return this.user;
   }

   public String getRev() {
      return this.rev;
   }

   public String getSlaveSdcId() {
      return this.slaveSdcId;
   }

   public int compareTo(CallbackInfo o) {
      return this.sdcURL.compareToIgnoreCase(o.sdcURL);
   }

   public boolean equals(Object o) {
      return this.compareTo((CallbackInfo)o) == 0;
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.sdcURL.toLowerCase()});
   }
}
