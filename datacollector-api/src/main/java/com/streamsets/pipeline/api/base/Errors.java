package com.streamsets.pipeline.api.base;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   API_00("Stage '{}' requires exactly {} output streams. There are '{}'."),
   API_01("Cannot convert {} field '{}' to Boolean"),
   API_02("Cannot convert {} field '{}' to Byte[]"),
   API_03("Cannot convert Byte[] to {}"),
   API_04("Cannot convert {} field '{}' to Byte"),
   API_05("Cannot convert {} field '{}' to Char"),
   API_06("Cannot parse '{}' to a Date. Use the following ISO 8601 UTC date format: yyyy-MM-dd'T'HH:mm'Z'."),
   API_07("Cannot convert {} field '{}' to Date"),
   API_08("Cannot convert {} field '{}' to Decimal"),
   API_09("Cannot convert {} field '{}' to Double"),
   API_10("Cannot convert {} field '{}' to Float"),
   API_11("Cannot convert {} field '{}' to Integer"),
   API_12("Cannot convert {} field '{}' to List"),
   API_13("Cannot convert List to {}"),
   API_14("Cannot convert {} field '{}' to Long"),
   API_15("Cannot convert {} field '{}' to Map"),
   API_16("Cannot convert Map to {}"),
   API_17("Cannot convert {} field '{}' to Short"),
   API_18("Cannot convert Map, List, or Byte[] to String"),
   API_19("Error while initializing stage: {}"),
   API_20("The stage implementation overridden the init() but didn't call super.init()"),
   API_21("Cannot convert {} field '{}' to ListMap"),
   API_22("Cannot convert ListMap to {}"),
   API_23("Cannot convert {} to File Ref Object"),
   API_24("Cannot convert FileRef Object to {}"),
   API_25("Cannot convert {} field '{}' to ZonedDateTime"),
   API_26("Cannot parse '{}' to a ZonedDateTime. Use ISO 8601 format with offset and zone, such as '2011-12-03T10:15:30+01:00[Europe/Paris]'");

   private final String humanReadableMessage;
   private final String technicalMessage;
   private final String remediationSteps;

   private Errors(String humanReadableMessage) {
      this(humanReadableMessage, "", "");
   }

   private Errors(String humanReadableMessage, String technicalMessage, String remediationSteps) {
      this.humanReadableMessage = humanReadableMessage;
      this.technicalMessage = technicalMessage;
      this.remediationSteps = remediationSteps;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.humanReadableMessage;
   }

   public String getTechnicalMessage() {
      return this.technicalMessage.isEmpty() ? this.humanReadableMessage : this.technicalMessage;
   }

   public String getRemediationSteps() {
      return this.remediationSteps;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{API_00, API_01, API_02, API_03, API_04, API_05, API_06, API_07, API_08, API_09, API_10, API_11, API_12, API_13, API_14, API_15, API_16, API_17, API_18, API_19, API_20, API_21, API_22, API_23, API_24, API_25, API_26};
   }
}
