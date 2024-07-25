package com.streamsets.datacollector.restapi.rbean.secrets;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.streamsets.datacollector.restapi.rbean.lang.RBean;
import com.streamsets.datacollector.restapi.rbean.lang.RDatetime;
import com.streamsets.datacollector.restapi.rbean.lang.REnum;
import com.streamsets.datacollector.restapi.rbean.lang.RLong;
import com.streamsets.datacollector.restapi.rbean.lang.RString;
import com.streamsets.datacollector.restapi.rbean.lang.RText;

public class RSecret extends RBean<RSecret> {
   private RString id = new RString();
   private RString vault = new RString();
   private RString name = new RString();
   private REnum<SecretType> type = new REnum<>();
   @JsonIgnore
   private RString uploadedFile;
   private RString value = new RString();
   private RString org = new RString();
   private RText comment = new RText();
   private RString createdBy = new RString();
   private RDatetime createdOn = new RDatetime();
   private RString lastModifiedBy = new RString();
   private RDatetime lastModifiedOn = new RDatetime();
   private RString dek = new RString();
   private RString kek = new RString();
   private RLong algorithm = new RLong();

   public RString getId() {
      return this.id;
   }

   public void setId(RString id) {
      this.id = id;
   }

   public RString getVault() {
      return this.vault;
   }

   public void setVault(RString vault) {
      this.vault = vault;
   }

   public RString getName() {
      return this.name;
   }

   public void setName(RString name) {
      this.name = name;
   }

   public RString getValue() {
      return this.value;
   }

   public void setValue(RString value) {
      this.value = value;
   }

   public RString getOrg() {
      return this.org;
   }

   public void setOrg(RString org) {
      this.org = org;
   }

   public RText getComment() {
      return this.comment;
   }

   public void setComment(RText comment) {
      this.comment = comment;
   }

   public RDatetime getCreatedOn() {
      return this.createdOn;
   }

   public void setCreatedOn(RDatetime createdOn) {
      this.createdOn = createdOn;
   }

   public RString getCreatedBy() {
      return this.createdBy;
   }

   public void setCreatedBy(RString createdBy) {
      this.createdBy = createdBy;
   }

   public RDatetime getLastModifiedOn() {
      return this.lastModifiedOn;
   }

   public void setLastModifiedOn(RDatetime lastModifiedOn) {
      this.lastModifiedOn = lastModifiedOn;
   }

   public RString getLastModifiedBy() {
      return this.lastModifiedBy;
   }

   public void setLastModifiedBy(RString lastModifiedBy) {
      this.lastModifiedBy = lastModifiedBy;
   }

   public RString getDek() {
      return this.dek;
   }

   public void setDek(RString dek) {
      this.dek = dek;
   }

   public RString getKek() {
      return this.kek;
   }

   public void setKek(RString kek) {
      this.kek = kek;
   }

   public RLong getAlgorithm() {
      return this.algorithm;
   }

   public void setAlgorithm(RLong algorithm) {
      this.algorithm = algorithm;
   }

   public REnum<SecretType> getType() {
      return type;
   }

   public void setType(REnum<SecretType> type) {
      this.type = type;
   }

   public RString isUploadedFile() {
      return this.uploadedFile;
   }

   public void setUploadedFile(RString uploadedFile) {
      this.uploadedFile = uploadedFile;
   }
}
