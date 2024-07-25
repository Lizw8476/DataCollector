package com.streamsets.pipeline.lib.remote;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   REMOTE_00("Failed to connect to {} with the providen credentials"),
   REMOTE_01("Given URI is invalid {}"),
   REMOTE_02("URI: '{}' is invalid. Must begin with 'ftp://' or 'sftp://'"),
   REMOTE_03("known_hosts file: {} does not exist or is not accessible"),
   REMOTE_04("Strict Host Checking is enabled but known_hosts file not specified"),
   REMOTE_05("Private Key file: {} does not exist or is not accessible"),
   REMOTE_06("Private Key authentication is supported only with SFTP"),
   REMOTE_07("Unrecognized authentication type {}"),
   REMOTE_08("Can't resolve credential: {}"),
   REMOTE_09("Error accessing remote directory: {}"),
   REMOTE_10("Unable to load Private Key: {}"),
   REMOTE_11("Unable to connect to remote host '{}' with given credentials. Please verify if the host is reachable, and the credentials and other configuration such as proxy configurations are valid. The logs may have more details. Message: {}"),
   REMOTE_12("Use Client Certificate for FTPS is enabled but FTPS Client Certificate Keystore File is not specified"),
   REMOTE_13("FTPS Truststore Provider is File but FTPS Truststore File is not specified"),
   REMOTE_14("Error attempting to load {}store from {}: {}"),
   REMOTE_15("Error attempting to create {}manager: {}"),
   REMOTE_16("Certificate Chain must contain at least one certificate"),
   REMOTE_17("The prefix of the url {} does not correspond to the selected protocol {}."),
   REMOTE_18("The url {} does not use an appropriate URL format.."),
   REMOTE_19("The proxy url {} does not use an appropriate URL format.."),
   REMOTE_20("Unable to connect to remote proxy '{}'. Please verify if the proxy is reachable. The logs may have more details. Message: {}"),
   REMOTE_21("Defined protocol and URL scheme do not match: {} - {}"),
   EXTERNAL_01("Broken transport; encountered EOF"),
   EXTERNAL_02("Stream closed");

   private final String msg;

   private Errors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{REMOTE_00, REMOTE_01, REMOTE_02, REMOTE_03, REMOTE_04, REMOTE_05, REMOTE_06, REMOTE_07, REMOTE_08, REMOTE_09, REMOTE_10, REMOTE_11, REMOTE_12, REMOTE_13, REMOTE_14, REMOTE_15, REMOTE_16, REMOTE_17, REMOTE_18, REMOTE_19, REMOTE_20, REMOTE_21, EXTERNAL_01, EXTERNAL_02};
   }
}
