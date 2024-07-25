package com.streamsets.pipeline.lib.crypto;

import com.amazonaws.encryptionsdk.CryptoAlgorithm;
import com.amazonaws.encryptionsdk.DataKey;
import com.amazonaws.encryptionsdk.EncryptedDataKey;
import com.amazonaws.encryptionsdk.MasterKeyProvider;
import com.amazonaws.encryptionsdk.MasterKeyRequest;
import com.amazonaws.encryptionsdk.exception.AwsCryptoException;
import com.amazonaws.encryptionsdk.exception.NoSuchMasterKeyException;
import com.amazonaws.encryptionsdk.exception.UnsupportedProviderException;
import com.amazonaws.encryptionsdk.jce.JceMasterKey;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

public class JceMasterKeyProvider extends MasterKeyProvider {
   private static final String PROVIDER_NAME = "streamsets-user";
   private final JceMasterKey masterKey;

   public JceMasterKeyProvider(byte[] masterKeyData, String keyId) {
      SecretKey cryptoKey = new SecretKeySpec(masterKeyData, "AES");
      this.masterKey = JceMasterKey.getInstance(cryptoKey, "JceMasterKeyProvider", keyId, "AES/GCM/NoPadding");
   }

   public String getDefaultProviderId() {
      return "streamsets-user";
   }

   public JceMasterKey getMasterKey(String provider, String keyId) throws UnsupportedProviderException, NoSuchMasterKeyException {
      return (JceMasterKey)this.masterKey.getMasterKey(provider, keyId);
   }

   public List getMasterKeysForEncryption(MasterKeyRequest request) {
      return Collections.singletonList(this.masterKey);
   }

   public DataKey decryptDataKey(CryptoAlgorithm algorithm, Collection encryptedDataKeys, Map encryptionContext) throws UnsupportedProviderException, AwsCryptoException {
      List exceptions = new ArrayList();
      Iterator var5 = encryptedDataKeys.iterator();

      while(var5.hasNext()) {
         EncryptedDataKey edk = (EncryptedDataKey)var5.next();

         try {
            DataKey result = this.masterKey.decryptDataKey(algorithm, Collections.singletonList(edk), encryptionContext);
            if (result != null) {
               return result;
            }
         } catch (Exception var8) {
            exceptions.add(var8);
         }
      }

      throw this.buildCannotDecryptDksException(exceptions);
   }
}
