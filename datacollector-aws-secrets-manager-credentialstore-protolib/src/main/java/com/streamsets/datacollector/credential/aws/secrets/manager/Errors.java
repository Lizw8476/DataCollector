package com.streamsets.datacollector.credential.aws.secrets.manager;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   AWS_SECRETS_MANAGER_CRED_STORE_00("Missing configuration '{}'"),
   AWS_SECRETS_MANAGER_CRED_STORE_01("Unable to connect to AWS Secrets Manager. Verify your configuration is correct. Message: {}"),
   AWS_SECRETS_MANAGER_CRED_STORE_02("Credential '{}' could not be retrieved"),
   AWS_SECRETS_MANAGER_CRED_STORE_03("Credential '{}' could not be retrieved'. Message: {}"),
   AWS_SECRETS_MANAGER_CRED_STORE_04("Key '{}' could not be be retrieved from Credential '{}'"),
   AWS_SECRETS_MANAGER_CRED_STORE_05("Security method must be set to 'accessKeys' or 'instanceProfile'"),
   AWS_SECRETS_MANAGER_CRED_STORE_06("If 'accessKeys' authentication method is selected, both 'accessKey' and 'secretKey' must be set");

   private final String message;

   private Errors(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{AWS_SECRETS_MANAGER_CRED_STORE_00, AWS_SECRETS_MANAGER_CRED_STORE_01, AWS_SECRETS_MANAGER_CRED_STORE_02, AWS_SECRETS_MANAGER_CRED_STORE_03, AWS_SECRETS_MANAGER_CRED_STORE_04, AWS_SECRETS_MANAGER_CRED_STORE_05, AWS_SECRETS_MANAGER_CRED_STORE_06};
   }
}
