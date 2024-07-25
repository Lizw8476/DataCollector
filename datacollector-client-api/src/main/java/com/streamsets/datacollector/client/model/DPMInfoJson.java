package com.streamsets.datacollector.client.model;

import java.util.List;

public class DPMInfoJson {
   private String baseURL;
   private String userID;
   private String userPassword;
   private String organization;
   private List<String> labels;

   public String getBaseURL() {
      return this.baseURL;
   }

   public void setBaseURL(String baseURL) {
      this.baseURL = baseURL;
   }

   public String getUserID() {
      return this.userID;
   }

   public void setUserID(String userID) {
      this.userID = userID;
   }

   public String getUserPassword() {
      return this.userPassword;
   }

   public void setUserPassword(String userPassword) {
      this.userPassword = userPassword;
   }

   public String getOrganization() {
      return this.organization;
   }

   public void setOrganization(String organization) {
      this.organization = organization;
   }

   public List<String> getLabels() {
      return this.labels;
   }

   public void setLabels(List<String> labels) {
      this.labels = labels;
   }
}
