package com.streamsets.pipeline.stage.processor.crypto;

import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.encryptionsdk.AwsCrypto;
import com.amazonaws.encryptionsdk.CommitmentPolicy;
import com.amazonaws.encryptionsdk.CryptoMaterialsManager;
import com.amazonaws.encryptionsdk.CryptoResult;
import com.amazonaws.encryptionsdk.DefaultCryptoMaterialsManager;
import com.amazonaws.encryptionsdk.MasterKeyProvider;
import com.amazonaws.encryptionsdk.caching.CachingCryptoMaterialsManager;
import com.amazonaws.encryptionsdk.caching.CryptoMaterialsCache;
import com.amazonaws.encryptionsdk.caching.LocalCryptoMaterialsCache;
import com.amazonaws.encryptionsdk.kms.KmsMasterKeyProvider;
import com.google.common.base.Charsets;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.crypto.AWSEncryptionProvider;
import com.streamsets.pipeline.lib.crypto.CryptoErrors;
import com.streamsets.pipeline.lib.crypto.EncryptionProvider;
import com.streamsets.pipeline.lib.crypto.JceMasterKeyProvider;
import com.streamsets.pipeline.stage.util.tls.SecurityProvider;
import java.security.Security;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

public class FieldEncrypter {
   private static final String SDC_FIELD_TYPE = "SDC_FIELD_TYPE";
   private static final ImmutableSet UNSUPPORTED_TYPES;
   private final FieldEncryptConfig conf;
   private final EncryptionMode mode;
   private Processor.Context context;
   private EncryptionProvider encryptionProvider;

   public FieldEncrypter(FieldEncryptConfig conf, EncryptionMode mode) {
      this.conf = conf;
      this.mode = mode;
   }

   public List init(List issues) {
      if (Security.getProvider(SecurityProvider.getSecurityProvider().getName()) == null) {
         Security.addProvider(SecurityProvider.getSecurityProvider());
      }

      if (this.conf.isDataKeyCaching() && !this.conf.getCipher().isSafeToCache()) {
         issues.add(this.getContext().createConfigIssue(ProcessorEncryptGroups.PROVIDER.name(), "conf.dataKeyCaching", CryptoErrors.CRYPTO_06, new Object[0]));
      }

      this.encryptionProvider = this.createProvider(issues);
      if (!issues.isEmpty()) {
         return issues;
      } else {
         issues.addAll(this.encryptionProvider.init(this.getContext()));
         return issues;
      }
   }

   public CryptoResult process(byte[] bytes, Map encryptionContext) {
      return this.encryptionProvider.process(bytes, encryptionContext);
   }

   private EncryptionProvider createProvider(List issues) {
      CryptoMaterialsManager cmManager = this.createCryptoMaterialsManager(issues);
      if (!issues.isEmpty()) {
         return null;
      } else {
         AwsCrypto crypto = AwsCrypto.builder().withEncryptionAlgorithm(this.conf.getCipher()).withEncryptionFrameSize(this.conf.getFrameSize()).withCommitmentPolicy(this.conf.getCipher().getKeyCommitmentAlgo_() != null ? CommitmentPolicy.RequireEncryptAllowDecrypt : CommitmentPolicy.ForbidEncryptAllowDecrypt).build();
         return AWSEncryptionProvider.builder().withMode(this.mode).withCrypto(crypto).withCmManager(cmManager).build();
      }
   }

   private CryptoMaterialsManager createCryptoMaterialsManager(List issues) {
      AWSCredentialsProvider credentialsProvider;
      try {
         credentialsProvider = AWSEncryptionProvider.getCredentialsProvider(this.conf.getAws().accessKeyId, this.conf.getAws().secretAccessKey);
      } catch (StageException var10) {
         issues.add(this.getContext().createConfigIssue(ProcessorEncryptGroups.PROVIDER.name(), "conf.aws.accessKeyId", CryptoErrors.CRYPTO_01, new Object[]{var10.toString()}));
         return null;
      }

      Object keyProvider;
      if (this.conf.getMasterKeyProvider() == MasterKeyProviders.AWS_KMS) {
         keyProvider = KmsMasterKeyProvider.builder().withCredentials(credentialsProvider).buildStrict(new String[]{this.conf.getAws().keyArn});
      } else {
         keyProvider = new JceMasterKeyProvider(Base64.getDecoder().decode(this.conf.getKey()), this.conf.getKeyId());
      }

      CryptoMaterialsCache cache = new LocalCryptoMaterialsCache(this.conf.getCacheCapacity());
      CryptoMaterialsManager cmManager = new DefaultCryptoMaterialsManager((MasterKeyProvider)keyProvider);

      long maxBytesPerKey;
      try {
         maxBytesPerKey = Long.parseLong(this.conf.getMaxBytesPerKey());
      } catch (NumberFormatException var9) {
         issues.add(this.getContext().createConfigIssue(ProcessorEncryptGroups.PROVIDER.name(), "conf.maxBytesPerKey", CryptoErrors.CRYPTO_04, new Object[]{this.conf.getMaxBytesPerKey()}));
         return null;
      }

      if (maxBytesPerKey < 1L) {
         issues.add(this.getContext().createConfigIssue(ProcessorEncryptGroups.PROVIDER.name(), "conf.maxBytesPerKey", CryptoErrors.CRYPTO_05, new Object[]{this.conf.getMaxBytesPerKey(), 1L, Long.MAX_VALUE}));
         return null;
      } else {
         if (this.conf.isDataKeyCaching()) {
            cmManager = CachingCryptoMaterialsManager.newBuilder().withMasterKeyProvider((MasterKeyProvider)keyProvider).withCache(cache).withMaxAge(this.conf.getMaxKeyAge(), TimeUnit.SECONDS).withMessageUseLimit(this.conf.getMaxRecordsPerKey()).withByteUseLimit(maxBytesPerKey).build();
         }

         return (CryptoMaterialsManager)cmManager;
      }
   }

   public Processor.Context getContext() {
      return this.context;
   }

   public void setContext(Processor.Context context) {
      this.context = context;
   }

   public Optional checkInputEncrypt(Record record, Field field) {
      if (UNSUPPORTED_TYPES.contains(field.getType())) {
         this.getContext().toError(record, CryptoErrors.CRYPTO_03, new Object[]{field.getType()});
         return Optional.empty();
      } else {
         return Optional.of(field);
      }
   }

   public Optional checkInputEncrypt(Field field) throws StageException {
      if (UNSUPPORTED_TYPES.contains(field.getType())) {
         throw new StageException(CryptoErrors.CRYPTO_03, new Object[]{field.getType()});
      } else {
         return Optional.of(field);
      }
   }

   public Optional checkInputDecrypt(Record record, Field field) {
      if (field.getType() != Type.BYTE_ARRAY) {
         this.getContext().toError(record, CryptoErrors.CRYPTO_02, new Object[]{field.getType()});
         return Optional.empty();
      } else {
         return Optional.of(field);
      }
   }

   public Optional checkInputDecrypt(Field field) throws StageException {
      if (field.getType() != Type.BYTE_ARRAY) {
         throw new StageException(CryptoErrors.CRYPTO_02, new Object[]{field.getType()});
      } else {
         return Optional.of(field);
      }
   }

   public byte[] prepareEncrypt(Field field, Map context) {
      context.put("SDC_FIELD_TYPE", field.getType().name());
      return field.getType() == Type.BYTE_ARRAY ? field.getValueAsByteArray() : field.getValueAsString().getBytes(Charsets.UTF_8);
   }

   public byte[] prepareDecrypt(Field field) {
      return field.getValueAsByteArray();
   }

   public Field createResultFieldDecrypt(CryptoResult result) {
      Field.Type fieldType = Type.valueOf((String)result.getEncryptionContext().getOrDefault("SDC_FIELD_TYPE", Type.BYTE_ARRAY.name()));
      return fieldType == Type.BYTE_ARRAY ? Field.create((byte[])result.getResult()) : Field.create(fieldType, new String((byte[])result.getResult()));
   }

   public Field createResultFieldEncrypt(CryptoResult result) {
      return Field.create((byte[])result.getResult());
   }

   static {
      UNSUPPORTED_TYPES = ImmutableSet.of(Type.MAP, Type.LIST, Type.LIST_MAP);
   }
}
