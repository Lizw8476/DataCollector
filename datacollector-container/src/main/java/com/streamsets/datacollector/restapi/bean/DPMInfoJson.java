package com.streamsets.datacollector.restapi.bean;

import java.util.List;
import java.util.Map;

public class DPMInfoJson {
   private String baseURL;
   private String userID;
   private String userPassword;
   private String organization;
   private List<String> labels;
   private List<Map<String, Object>> dpmUserList;
   private List<Map<String, Object>> dpmGroupList;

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

   public List<Map<String, Object>> getDpmUserList() {
      return this.dpmUserList;
   }

   public void setDpmUserList(List<Map<String, Object>> dpmUserList) {
      this.dpmUserList = dpmUserList;
   }

   public List<Map<String, Object>> getDpmGroupList() {
      return this.dpmGroupList;
   }

   public void setDpmGroupList(List<Map<String, Object>> dpmGroupList) {
      this.dpmGroupList = dpmGroupList;
   }
}
