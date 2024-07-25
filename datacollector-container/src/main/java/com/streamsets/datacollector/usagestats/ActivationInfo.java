package com.streamsets.datacollector.usagestats;

import com.streamsets.datacollector.activation.Activation;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class ActivationInfo {
   String activationType;
   String sdcId;
   boolean isValid;
   long firstUseOn;
   long expiration;
   List<String> validSdcIds;
   Map<String, Object> additionalInfo;

   /** @deprecated */
   @Deprecated
   public ActivationInfo() {
   }

   public ActivationInfo(Activation activation) {
      if (activation != null) {
         Activation.Info info = activation.getInfo();
         if (info != null) {
            this.activationType = info.getType();
            this.sdcId = info.getSdcId();
            this.isValid = info.isValid();
            this.firstUseOn = info.getFirstUse();
            this.expiration = info.getExpiration();
            this.validSdcIds = info.getValidSdcIds();
            this.additionalInfo = null == info.getAdditionalInfo() ? null : info.getAdditionalInfo().entrySet().stream().filter((e) -> {
               return !(e.getKey()).startsWith("user");
            }).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
         }
      }
   }

   public String getActivationType() {
      return this.activationType;
   }

   public ActivationInfo setActivationType(String activationType) {
      this.activationType = activationType;
      return this;
   }

   public String getSdcId() {
      return this.sdcId;
   }

   public ActivationInfo setSdcId(String sdcId) {
      this.sdcId = sdcId;
      return this;
   }

   public boolean isValid() {
      return this.isValid;
   }

   public ActivationInfo setValid(boolean valid) {
      this.isValid = valid;
      return this;
   }

   public long getFirstUseOn() {
      return this.firstUseOn;
   }

   public ActivationInfo setFirstUseOn(long firstUseOn) {
      this.firstUseOn = firstUseOn;
      return this;
   }

   public long getExpiration() {
      return this.expiration;
   }

   public ActivationInfo setExpiration(long expiration) {
      this.expiration = expiration;
      return this;
   }

   public List getValidSdcIds() {
      return this.validSdcIds;
   }

   public ActivationInfo setValidSdcIds(List validSdcIds) {
      this.validSdcIds = validSdcIds;
      return this;
   }

   public Map getAdditionalInfo() {
      return this.additionalInfo;
   }

   public ActivationInfo setAdditionalInfo(Map additionalInfo) {
      this.additionalInfo = additionalInfo;
      return this;
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         ActivationInfo that = (ActivationInfo)o;
         return this.isValid == that.isValid && this.firstUseOn == that.firstUseOn && this.expiration == that.expiration && Objects.equals(this.activationType, that.activationType) && Objects.equals(this.sdcId, that.sdcId) && Objects.equals(this.validSdcIds, that.validSdcIds) && Objects.equals(this.additionalInfo, that.additionalInfo);
      } else {
         return false;
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.activationType, this.sdcId, this.isValid, this.firstUseOn, this.expiration, this.validSdcIds, this.additionalInfo});
   }
}
