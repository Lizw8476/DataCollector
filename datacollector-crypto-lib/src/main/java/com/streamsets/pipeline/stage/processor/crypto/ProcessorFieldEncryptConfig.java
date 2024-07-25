package com.streamsets.pipeline.stage.processor.crypto;

import com.amazonaws.encryptionsdk.CryptoAlgorithm;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProcessorFieldEncryptConfig implements FieldEncryptConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Mode",
      description = "Select whether to encrypt or decrypt fields",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "ACTION"
   )
   @ValueChooserModel(EncryptionModeChooserValues.class)
   public EncryptionMode mode;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Fields",
      description = "Fields to encrypt",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "ACTION"
   )
   @FieldSelectorModel
   public List fieldPaths;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Master Key Provider",
      description = "Selects the provider of the master key provider.",
      defaultValue = "USER",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "PROVIDER"
   )
   @ValueChooserModel(MasterKeyProviderChoices.class)
   public MasterKeyProviders masterKeyProvider;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Cipher",
      defaultValue = "ALG_AES_256_GCM_IV12_TAG16_HKDF_SHA384_ECDSA_P384",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "PROVIDER"
   )
   @ValueChooserModel(CryptoAlgorithmChoices.class)
   public CryptoAlgorithm cipher;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Frame Size",
      description = "Framing can be disabled by setting the frame size to 0.",
      defaultValue = "4096",
      min = 0L,
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "PROVIDER"
   )
   public int frameSize = 4096;
   @ConfigDefBean(
      groups = {"PROVIDER"}
   )
   public AmazonKMSConfig aws = new AmazonKMSConfig();
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Base64 Encoded Key",
      description = "Enter an encoded key, use a Base64 function to encode a string, or use a credential function to retrieve the key from a credential store.",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "masterKeyProvider",
   triggeredByValues = {"USER"}
)},
      group = "PROVIDER"
   )
   public CredentialValue key;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Key ID (Optional)",
      description = "An optional identifier for the master key used to encrypt the data.",
      displayPosition = 41,
      displayMode = DisplayMode.BASIC,
      dependencies = {@Dependency(
   configName = "masterKeyProvider",
   triggeredByValues = {"USER"}
)},
      group = "PROVIDER"
   )
   public String keyId;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Encryption Context (AAD)",
      dependencies = {@Dependency(
   configName = "mode",
   triggeredByValues = {"ENCRYPT"}
)},
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      group = "PROVIDER"
   )
   public Map<String, String> context = new HashMap();
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Data Key Caching",
      defaultValue = "true",
      description = "Data key caching can improve performance, reduce cost, and help you stay within service limits.",
      dependencies = {@Dependency(
   configName = "mode",
   triggeredByValues = {"ENCRYPT"}
)},
      displayPosition = 110,
      displayMode = DisplayMode.BASIC,
      group = "PROVIDER"
   )
   public boolean dataKeyCaching;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Cache Capacity",
      defaultValue = "10",
      min = 1L,
      description = "Maximum number of data keys to keep, regardless of TTL/usage settings.",
      dependencies = {@Dependency(
   configName = "dataKeyCaching",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "mode",
   triggeredByValues = {"ENCRYPT"}
)},
      displayPosition = 120,
      displayMode = DisplayMode.BASIC,
      group = "PROVIDER"
   )
   public int cacheCapacity;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Data Key Age",
      description = "Maximum duration to reuse data keys.",
      defaultValue = "60",
      min = 1L,
      dependencies = {@Dependency(
   configName = "dataKeyCaching",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "mode",
   triggeredByValues = {"ENCRYPT"}
)},
      displayPosition = 130,
      displayMode = DisplayMode.BASIC,
      group = "PROVIDER"
   )
   public long maxKeyAge;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Records per Data Key",
      description = "Maximum number of records to encrypt with the same key.",
      defaultValue = "10000",
      min = 1L,
      max = 4294967296L,
      dependencies = {@Dependency(
   configName = "dataKeyCaching",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "mode",
   triggeredByValues = {"ENCRYPT"}
)},
      displayPosition = 140,
      displayMode = DisplayMode.BASIC,
      group = "PROVIDER"
   )
   public long maxRecordsPerKey;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Max Bytes per Data Key",
      description = "Maximum number of bytes to encrypt with the same key.",
      defaultValue = "9223372036854775807",
      dependencies = {@Dependency(
   configName = "dataKeyCaching",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "mode",
   triggeredByValues = {"ENCRYPT"}
)},
      displayPosition = 150,
      displayMode = DisplayMode.BASIC,
      group = "PROVIDER"
   )
   public String maxBytesPerKey;

   public EncryptionMode getMode() {
      return this.mode;
   }

   public List getFieldPaths() {
      return this.fieldPaths;
   }

   public MasterKeyProviders getMasterKeyProvider() {
      return this.masterKeyProvider;
   }

   public CryptoAlgorithm getCipher() {
      return this.cipher;
   }

   public int getFrameSize() {
      return this.frameSize;
   }

   public AmazonKMSConfig getAws() {
      return this.aws;
   }

   public String getKey() {
      return this.key.get();
   }

   public String getKeyId() {
      return this.keyId;
   }

   public Map getContext() {
      return this.context;
   }

   public boolean isDataKeyCaching() {
      return this.dataKeyCaching;
   }

   public int getCacheCapacity() {
      return this.cacheCapacity;
   }

   public long getMaxKeyAge() {
      return this.maxKeyAge;
   }

   public long getMaxRecordsPerKey() {
      return this.maxRecordsPerKey;
   }

   public String getMaxBytesPerKey() {
      return this.maxBytesPerKey;
   }
}
