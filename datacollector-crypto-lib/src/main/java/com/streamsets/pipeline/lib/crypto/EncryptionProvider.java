package com.streamsets.pipeline.lib.crypto;

import com.amazonaws.encryptionsdk.CryptoResult;
import com.streamsets.pipeline.api.Stage;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@FunctionalInterface
public interface EncryptionProvider {
   default List init(Stage.Context context) {
      return Collections.emptyList();
   }

   CryptoResult process(byte[] var1, Map var2);
}
