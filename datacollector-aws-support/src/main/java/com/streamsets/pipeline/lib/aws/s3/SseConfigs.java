package com.streamsets.pipeline.lib.aws.s3;

import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.aws.SseOption;
import java.util.Map;

public interface SseConfigs {
   SseOption getEncryption();

   Map getEncryptionContext();

   CredentialValue getKmsKeyId();

   CredentialValue getCustomerKey();

   CredentialValue getCustomerKeyMd5();
}
