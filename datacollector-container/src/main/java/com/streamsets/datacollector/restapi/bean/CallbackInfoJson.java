package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.callback.CallbackInfo;
import com.streamsets.datacollector.callback.CallbackObjectType;

public class CallbackInfoJson {
   private final CallbackInfo callbackInfo;

   @JsonCreator
   public CallbackInfoJson(@JsonProperty("user") String user, @JsonProperty("name") String name, @JsonProperty("rev") String rev, @JsonProperty("sdcClusterToken") String sdcClusterToken, @JsonProperty("sdcSlaveToken") String sdcSlaveToken, @JsonProperty("sdcURL") String sdcURL, @JsonProperty("adminToken") String adminToken, @JsonProperty("creatorToken") String creatorToken, @JsonProperty("managerToken") String managerToken, @JsonProperty("guestToken") String guestToken, @JsonProperty("callbackObjectType") CallbackObjectType callbackObjectType, @JsonProperty("callbackObject") String callbackObject, @JsonProperty("slaveSdcId") String slaveSdcId) {
      this.callbackInfo = new CallbackInfo(user, name, rev, sdcClusterToken, sdcSlaveToken, sdcURL, adminToken, creatorToken, managerToken, guestToken, callbackObjectType, callbackObject, slaveSdcId);
   }

   public CallbackInfoJson(CallbackInfo callbackInfo) {
      this.callbackInfo = callbackInfo;
   }

   public String getUser() {
      return this.callbackInfo.getUser();
   }

   public String getName() {
      return this.callbackInfo.getName();
   }

   public String getRev() {
      return this.callbackInfo.getRev();
   }

   public CallbackObjectType getCallbackObjectType() {
      return this.callbackInfo.getCallbackObjectType();
   }

   public String getCallbackObject() {
      return this.callbackInfo.getCallbackObject();
   }

   public String getSdcClusterToken() {
      return this.callbackInfo.getSdcClusterToken();
   }

   public String getSdcSlaveToken() {
      return this.callbackInfo.getSdcSlaveToken();
   }

   public String getSdcURL() {
      return this.callbackInfo.getSdcURL();
   }

   public String getAdminToken() {
      return this.callbackInfo.getAdminToken();
   }

   public String getCreatorToken() {
      return this.callbackInfo.getCreatorToken();
   }

   public String getManagerToken() {
      return this.callbackInfo.getManagerToken();
   }

   public String getGuestToken() {
      return this.callbackInfo.getGuestToken();
   }

   public String getSlaveSdcId() {
      return this.callbackInfo.getSlaveSdcId();
   }

   @JsonIgnore
   public CallbackInfo getCallbackInfo() {
      return this.callbackInfo;
   }
}
