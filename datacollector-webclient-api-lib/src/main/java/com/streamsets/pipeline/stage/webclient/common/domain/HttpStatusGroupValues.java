package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;

public enum HttpStatusGroupValues implements Label {
   Default(false, Integer.MAX_VALUE, Integer.MIN_VALUE, "Default"),
   Informational(true, 100, 199, "Informational"),
   Successful(true, 200, 299, "Successful"),
   Redirection(true, 300, 399, "Redirection"),
   ClientError(true, 400, 499, "Client Error"),
   ServerError(true, 500, 599, "Server Error"),
   UnknownError(false, 1, Integer.MAX_VALUE, "Unknown Error"),
   WrongError(false, Integer.MIN_VALUE, 0, "Wrong Error");

   private final boolean standard;
   private final int low;
   private final int high;
   private final String label;

   private HttpStatusGroupValues(boolean standard, int low, int high, String label) {
      this.standard = standard;
      this.low = low;
      this.high = high;
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   public boolean its(int status) {
      return status >= this.low && status <= this.high;
   }

   public static HttpStatusGroupValues group(int status) {
      HttpStatusGroupValues[] var1 = values();
      int var2 = var1.length;

      int var3;
      HttpStatusGroupValues group;
      for(var3 = 0; var3 < var2; ++var3) {
         group = var1[var3];
         if (group.standard && group.its(status)) {
            return group;
         }
      }

      var1 = values();
      var2 = var1.length;

      for(var3 = 0; var3 < var2; ++var3) {
         group = var1[var3];
         if (!group.standard && group.its(status)) {
            return group;
         }
      }

      throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0031, new Object[0]);
   }

   // $FF: synthetic method
   private static HttpStatusGroupValues[] $values() {
      return new HttpStatusGroupValues[]{Default, Informational, Successful, Redirection, ClientError, ServerError, UnknownError, WrongError};
   }
}
