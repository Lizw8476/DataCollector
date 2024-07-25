package com.streamsets.pipeline.stage.common.mongodb.atlas;

import com.mongodb.MongoConfigurationException;
import com.mongodb.MongoQueryException;
import com.mongodb.MongoSecurityException;
import com.mongodb.MongoTimeoutException;
import com.streamsets.pipeline.api.ConfigIssue;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBAtlasCoreConfigBean;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBAtlasParameters;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBErrors;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MongoDBAtlasErrorInterpreter {
   private Stage.Context context;
   private MongoDBAtlasCoreConfigBean configBean;
   private Exception cause;
   private ErrorCode err;
   private String errorMsg;
   private String interpretedErrorMsg;
   private MongoDBAtlasParameters param;
   private ConfigIssue issue;
   private StageException exception;
   private Pattern pattern;
   private Matcher matcher;
   private static final String RAW_ERROR_PREFIX = "RAW ERROR: ";

   private MongoDBAtlasErrorInterpreter() {
   }

   public static MongoDBAtlasErrorInterpreter getInterpreter() {
      return new MongoDBAtlasErrorInterpreter();
   }

   public MongoDBAtlasErrorInterpreter interpret(Stage.Context context, MongoDBAtlasCoreConfigBean configBean, Exception e) {
      this.context = context;
      this.configBean = configBean;
      this.cause = e;
      this.errorMsg = this.cause.getMessage();
      this.interpretedErrorMsg = null;
      if (e instanceof MongoTimeoutException) {
         this.interpretTimeoutException();
      } else if (e instanceof MongoConfigurationException) {
         this.interpretMongoConfigurationException();
      } else if (e instanceof MongoQueryException) {
         this.interpretMongoQueryException();
      } else if (e instanceof MongoSecurityException) {
         this.interpretMongoSecurityException();
      } else {
         this.param = MongoDBAtlasParameters.CONNECTION_STRING;
         this.err = MongoDBErrors.MONGODB_22;
      }

      this.storeInterpretation();
      return this;
   }

   public ConfigIssue asConfigIssue() {
      return this.issue;
   }

   public StageException asException() {
      return this.exception;
   }

   private void interpretTimeoutException() {
      this.err = MongoDBErrors.MONGODB_53;
      this.param = MongoDBAtlasParameters.CONNECTION_STRING;
      boolean isAtlas = this.configBean.connection.connectionString.matches(".*\\.mongodb\\.net");
      if (isAtlas) {
         if (this.errorMsg.matches("Timed out after [0-9]+ ms while waiting for a server that matches.*") || this.errorMsg.matches(".*Socket Closed.*")) {
            this.err = MongoDBErrors.MONGODB_23;
            this.interpretedErrorMsg = "";

            try {
               this.interpretedErrorMsg = getPublicIp(new URL("http://checkip.amazonaws.com"));
            } catch (MalformedURLException var3) {
            }
         }
      } else if (this.errorMsg.matches(".*Prematurely reached end of stream.*")) {
         this.param = MongoDBAtlasParameters.TLS_MODE;
         this.err = MongoDBErrors.MONGODB_04;
      } else if (this.errorMsg.matches(".*Exception opening socket.*")) {
         this.err = MongoDBErrors.MONGODB_07;
         this.pattern = Pattern.compile("address=(.*?),");
         this.matcher = this.pattern.matcher(this.errorMsg);
         this.interpretedErrorMsg = this.matcher.find() && this.matcher.groupCount() > 0 ? this.matcher.group(1) : this.configBean.connection.connectionString;
      } else if (this.errorMsg.matches(".*UnknownHostException.*")) {
         this.err = MongoDBErrors.MONGODB_09;
         this.pattern = Pattern.compile("UnknownHostException: (.*?)}");
         this.matcher = this.pattern.matcher(this.errorMsg);
         this.interpretedErrorMsg = this.matcher.find() && this.matcher.groupCount() > 0 ? this.matcher.group(1) : this.configBean.connection.connectionString;
      }

   }

   private void interpretMongoSecurityException() {
      this.param = this.configBean.connection.username.get().isEmpty() ? MongoDBAtlasParameters.CONNECTION_STRING : MongoDBAtlasParameters.USERNAME;
      this.err = MongoDBErrors.MONGODB_35;
      if (this.errorMsg.matches(".*Exception authenticating.*")) {
         this.interpretedErrorMsg = this.errorMsg.replace("Exception authenticating", "").replace("MongoCredential {", "").replace("}", "");
      }

   }

   private void interpretMongoQueryException() {
      this.param = MongoDBAtlasParameters.COLLECTION;
      this.err = MongoDBErrors.MONGODB_22;
      if (this.errorMsg.matches(".*error message '.*")) {
         this.pattern = Pattern.compile("error message '(.*)'");
         this.matcher = this.pattern.matcher(this.errorMsg);
         this.interpretedErrorMsg = this.matcher.find() ? this.matcher.group(1) : this.errorMsg;
      }

   }

   private void interpretMongoConfigurationException() {
      this.param = MongoDBAtlasParameters.CONNECTION_STRING;
      if (this.errorMsg.matches(".*TXT.*")) {
         this.err = MongoDBErrors.MONGODB_09;
         this.interpretedErrorMsg = this.errorMsg.replace("Unable to look up TXT record for host ", "");
      }

   }

   private void storeInterpretation() {
      if (Objects.nonNull(this.interpretedErrorMsg)) {
         this.issue = this.context.createConfigIssue(this.param.group(), this.param.path(), this.err, new Object[]{this.interpretedErrorMsg, "RAW ERROR: " + this.cause.toString(), this.cause.getCause()});
         this.exception = new StageException(this.err, new Object[]{this.interpretedErrorMsg, "RAW ERROR: " + this.cause.getMessage(), this.cause.getCause()});
      } else {
         this.issue = this.context.createConfigIssue(this.param.group(), this.param.path(), this.err, new Object[]{this.cause.getMessage(), this.cause.toString(), this.cause.getCause()});
         this.exception = new StageException(this.err, new Object[]{this.cause.getMessage(), this.cause.getCause()});
      }

   }

   private static String getPublicIp(URL ipChecker) {
      try {
         BufferedReader in = new BufferedReader(new InputStreamReader(ipChecker.openStream()));

         String var2;
         try {
            var2 = in.readLine();
         } catch (Throwable var5) {
            try {
               in.close();
            } catch (Throwable var4) {
               var5.addSuppressed(var4);
            }

            throw var5;
         }

         in.close();
         return var2;
      } catch (Exception var6) {
         return "";
      }
   }
}
