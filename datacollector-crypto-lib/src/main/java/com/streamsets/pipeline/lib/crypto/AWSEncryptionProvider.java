package com.streamsets.pipeline.lib.crypto;

import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.auth.DefaultAWSCredentialsProviderChain;
import com.amazonaws.encryptionsdk.AwsCrypto;
import com.amazonaws.encryptionsdk.CryptoMaterialsManager;
import com.amazonaws.encryptionsdk.CryptoResult;
import com.amazonaws.encryptionsdk.exception.BadCiphertextException;
import com.amazonaws.encryptionsdk.exception.ParseException;
import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.processor.crypto.EncryptionMode;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class AWSEncryptionProvider implements EncryptionProvider {
   private EncryptionMode mode;
   private AwsCrypto crypto;
   private CryptoMaterialsManager cmManager;

   public static Builder builder() {
      return new Builder();
   }

   public static AWSCredentialsProvider getCredentialsProvider(CredentialValue accessKeyId, CredentialValue secretKey) throws StageException {
      Object credentialsProvider;
      if (accessKeyId != null && secretKey != null && !accessKeyId.get().isEmpty() && !secretKey.get().isEmpty()) {
         credentialsProvider = new AWSStaticCredentialsProvider(new BasicAWSCredentials(accessKeyId.get(), secretKey.get()));
      } else {
         credentialsProvider = new DefaultAWSCredentialsProviderChain();
      }

      return (AWSCredentialsProvider)credentialsProvider;
   }

   private AWSEncryptionProvider(EncryptionMode mode, AwsCrypto crypto, CryptoMaterialsManager cmManager) {
      this.mode = mode;
      this.crypto = crypto;
      this.cmManager = cmManager;
   }

   public List init(Stage.Context context) {
      return Collections.emptyList();
   }

   public CryptoResult process(byte[] in, Map context) {
      try {
         CryptoResult result;
         if (this.mode == EncryptionMode.ENCRYPT) {
            result = this.crypto.encryptData(this.cmManager, in, context);
         } else {
            result = this.crypto.decryptData(this.cmManager, in);
         }

         return result;
      } catch (ParseException | BadCiphertextException var5) {
         throw new FieldEncryptionException(CryptoErrors.CRYPTO_07, new Object[]{var5});
      }
   }

   // $FF: synthetic method
   AWSEncryptionProvider(EncryptionMode x0, AwsCrypto x1, CryptoMaterialsManager x2, Object x3) {
      this(x0, x1, x2);
   }

   public static final class Builder {
      private EncryptionMode mode;
      private AwsCrypto crypto;
      private CryptoMaterialsManager cmManager;

      private Builder() {
      }

      public Builder withMode(EncryptionMode mode) {
         this.mode = mode;
         return this;
      }

      public Builder withCrypto(AwsCrypto crypto) {
         this.crypto = crypto;
         return this;
      }

      public Builder withCmManager(CryptoMaterialsManager cmManager) {
         this.cmManager = cmManager;
         return this;
      }

      public AWSEncryptionProvider build() {
         return new AWSEncryptionProvider((EncryptionMode)Preconditions.checkNotNull(this.mode, "EncryptionMode is a required parameter"), (AwsCrypto)Preconditions.checkNotNull(this.crypto, "AwsCrypto is a required parameter"), (CryptoMaterialsManager)Preconditions.checkNotNull(this.cmManager, "CryptoMaterialsManager is a required parameter"));
      }

      // $FF: synthetic method
      Builder(Object x0) {
         this();
      }
   }
}
