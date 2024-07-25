package com.streamsets.datacollector.lib.emr.validation;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

public enum AWSErrorCodes {
   UNKNOWN("Unknown"),
   INVALID_ACCESS_KEY_ID("InvalidAccessKeyId"),
   SIGNATURE_DOES_NOT_MATCH("SignatureDoesNotMatch"),
   UNRECOGNIZED_CLIENT("UnrecognizedClientException"),
   INVALID_SIGNATURE("InvalidSignatureException");

   private static final Map MAP = (Map)Arrays.stream(values()).collect(Collectors.toMap((v) -> {
      return v.codeName;
   }, (v) -> {
      return v;
   }));
   private final String codeName;

   private AWSErrorCodes(String codeName) {
      this.codeName = codeName;
   }

   public static AWSErrorCodes fromCodeName(String codeName) {
      return (AWSErrorCodes)MAP.getOrDefault(codeName, UNKNOWN);
   }

   // $FF: synthetic method
   private static AWSErrorCodes[] $values() {
      return new AWSErrorCodes[]{UNKNOWN, INVALID_ACCESS_KEY_ID, SIGNATURE_DOES_NOT_MATCH, UNRECOGNIZED_CLIENT, INVALID_SIGNATURE};
   }
}
