package com.streamsets.lib.security.http;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Map;

public enum SSOError {
   SSO_01("User not authenticated"),
   SSO_02("Error while validating app token for component Id {}: {}"),
   SSO_03("Error while validating user token : {}");

   private final String errorMessage;

   private SSOError(String errorMessage) {
      this.errorMessage = errorMessage;
   }

   public Map toResponse(String... params) {
      return ImmutableMap.of("ISSUES", ImmutableList.of(ImmutableMap.of("code", this.name(), "message", Utils.format(this.errorMessage, params))));
   }

   // $FF: synthetic method
   private static SSOError[] $values() {
      return new SSOError[]{SSO_01, SSO_02, SSO_03};
   }
}
