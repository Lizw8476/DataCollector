package com.streamsets.pipeline.stage.destination.s3;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.aws.SseOption;
import com.streamsets.pipeline.lib.aws.SseOptionChooserValues;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.codehaus.jackson.map.ObjectMapper;

public class S3TargetSSEConfigBean {
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Server-Side Encryption",
      description = "Whether or not to enable server-side encryption",
      defaultValue = "false",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean useSSE;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Server-Side Encryption Option",
      description = "Server-Side Encryption Option",
      defaultValue = "S3",
      displayPosition = 20,
      dependsOn = "useSSE",
      triggeredByValue = {"true"},
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   @ValueChooserModel(SseOptionChooserValues.class)
   public SseOption encryption;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "AWS KMS Key ARN",
      description = "AWS KMS master encryption key that was used for the object. The KMS key you specify in the policy must use the \"arn:aws:kms:region:acct-id:key/key-id\" format.",
      displayPosition = 30,
      dependsOn = "encryption",
      triggeredByValue = {"KMS"},
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public CredentialValue kmsKeyId;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Encryption Context",
      description = "Set of key-value pairs that you can pass to AWS KMS",
      displayPosition = 40,
      dependsOn = "encryption",
      triggeredByValue = {"KMS"},
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   @ListBeanModel
   public List encryptionContext = new ArrayList();
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Customer Encryption Key",
      description = "256-bit, base64-encoded encryption key for Amazon S3 to use to encrypt or decrypt your data",
      displayPosition = 50,
      dependsOn = "encryption",
      triggeredByValue = {"CUSTOMER"},
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public CredentialValue customerKey;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Customer Encryption Key MD5",
      description = "Base64-encoded 128-bit MD5 digest of the encryption key according to RFC 1321",
      displayPosition = 60,
      dependsOn = "encryption",
      triggeredByValue = {"CUSTOMER"},
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public CredentialValue customerKeyMd5;

   public String resolveAndEncodeEncryptionContext() throws StageException {
      if (this.encryptionContext != null && !this.encryptionContext.isEmpty()) {
         Map plainEncryptionContext = new HashMap();
         Iterator var2 = this.encryptionContext.iterator();

         while(var2.hasNext()) {
            EncryptionContextBean entry = (EncryptionContextBean)var2.next();
            if (entry.key != null && !entry.key.isEmpty()) {
               plainEncryptionContext.put(entry.key, entry.value.get());
            }
         }

         if (!plainEncryptionContext.isEmpty()) {
            try {
               String json = (new ObjectMapper()).writeValueAsString(plainEncryptionContext);
               return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
            } catch (IOException var4) {
               throw new StageException(Errors.S3_10, new Object[]{var4});
            }
         }
      }

      return null;
   }
}
