package com.streamsets.pipeline.lib.salesforce.connection;

import java.io.Serializable;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;

@XmlRootElement
public class SalesforceJWTResponse implements Serializable {
   @XmlElement(
      name = "access_token"
   )
   private String accessToken;
   @XmlElement(
      name = "scope"
   )
   private String scope;
   @XmlElement(
      name = "instance_url"
   )
   private String instanceUrl;
   @XmlElement(
      name = "id"
   )
   private String id;
   @XmlElement(
      name = "token_type"
   )
   private String tokenType;

   public String getAccessToken() {
      return this.accessToken;
   }

   public void setAccessToken(String accessToken) {
      this.accessToken = accessToken;
   }

   public String getScope() {
      return this.scope;
   }

   public void setScope(String scope) {
      this.scope = scope;
   }

   public String getInstanceUrl() {
      return this.instanceUrl;
   }

   public void setInstanceUrl(String instanceUrl) {
      this.instanceUrl = instanceUrl;
   }

   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   public String getTokenType() {
      return this.tokenType;
   }

   public void setTokenType(String tokenType) {
      this.tokenType = tokenType;
   }
}
