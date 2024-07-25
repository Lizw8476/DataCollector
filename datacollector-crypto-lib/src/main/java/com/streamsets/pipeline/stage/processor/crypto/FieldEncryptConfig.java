package com.streamsets.pipeline.stage.processor.crypto;

import com.amazonaws.encryptionsdk.CryptoAlgorithm;
import java.util.List;
import java.util.Map;

public interface FieldEncryptConfig {
   EncryptionMode getMode();

   List getFieldPaths();

   MasterKeyProviders getMasterKeyProvider();

   CryptoAlgorithm getCipher();

   int getFrameSize();

   AmazonKMSConfig getAws();

   String getKey();

   String getKeyId();

   Map getContext();

   boolean isDataKeyCaching();

   int getCacheCapacity();

   long getMaxKeyAge();

   long getMaxRecordsPerKey();

   String getMaxBytesPerKey();
}
