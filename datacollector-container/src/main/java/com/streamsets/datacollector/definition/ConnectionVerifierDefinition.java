package com.streamsets.datacollector.definition;

import com.streamsets.pipeline.api.impl.Utils;

public class ConnectionVerifierDefinition {
   private String verifierClass;
   private String verifierConnectionFieldName;
   private String verifierConnectionSelectionFieldName;
   private String verifierType;
   private String library;

   public ConnectionVerifierDefinition() {
   }

   public ConnectionVerifierDefinition(String verifierClass, String verifierConnectionFieldName, String verifierConnectionSelectionFieldName, String verifierType, String library) {
      this.verifierClass = verifierClass;
      this.verifierConnectionFieldName = verifierConnectionFieldName;
      this.verifierConnectionSelectionFieldName = verifierConnectionSelectionFieldName;
      this.verifierType = verifierType;
      this.library = library;
   }

   public String getVerifierClass() {
      return this.verifierClass;
   }

   public String getVerifierConnectionFieldName() {
      return this.verifierConnectionFieldName;
   }

   public String getVerifierConnectionSelectionFieldName() {
      return this.verifierConnectionSelectionFieldName;
   }

   public String getVerifierType() {
      return this.verifierType;
   }

   public String getLibrary() {
      return this.library;
   }

   public String toString() {
      return Utils.format("ConnectionVerifierDefinition[verifierClass='{}', verifierConnectionFieldName='{}', verifierConnectionSelectionFieldName='{}', verifierType='{}', library='{}']", new Object[]{this.verifierClass, this.verifierConnectionFieldName, this.verifierConnectionSelectionFieldName, this.verifierType, this.library});
   }
}
