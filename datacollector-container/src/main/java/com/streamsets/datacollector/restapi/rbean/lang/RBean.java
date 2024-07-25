package com.streamsets.datacollector.restapi.rbean.lang;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

public abstract class RBean<B extends RBean> extends RType<B> {
   private Long dataVersion;
   private String readOnlySignature;
   private boolean failed;

   public abstract RString getId();

   @JsonIgnore
   public RString getAclId() {
      return this.getId();
   }

   public void setAclId(RString id) {
   }

   public abstract void setId(RString var1);

   @JsonInclude(Include.NON_NULL)
   public Long getDataVersion() {
      return this.dataVersion;
   }

   public void setDataVersion(Long dataVersion) {
      this.dataVersion = dataVersion;
   }

   @JsonInclude(Include.NON_NULL)
   public String getReadOnlySignature() {
      return this.readOnlySignature;
   }

   public void setReadOnlySignature(String readOnlySignature) {
      this.readOnlySignature = readOnlySignature;
   }

   @JsonIgnore
   public boolean hasFailed() {
      return this.failed;
   }

   public void fail() {
      this.failed = true;
   }
}
