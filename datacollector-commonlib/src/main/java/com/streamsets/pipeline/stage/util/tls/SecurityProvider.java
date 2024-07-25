package com.streamsets.pipeline.stage.util.tls;

import java.security.Provider;
import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SecurityProvider {
   private static final Logger LOG = LoggerFactory.getLogger(SecurityProvider.class);
   private static Provider provider = null;
   private static final String[] SECURITY_PROVIDERS_IMPLS = new String[]{"org.bouncycastle.jce.provider.BouncyCastleProvider", "org.bouncycastle.jcajce.provider.BouncyCastleFipsProvider", "org.bouncycastle.pqc.jcajce.provider.BouncyCastlePQCProvider"};

   private SecurityProvider() {
   }

   public static Provider getSecurityProvider() {
      return provider;
   }

   static {
      String[] var0 = SECURITY_PROVIDERS_IMPLS;
      int var1 = var0.length;

      for(int var2 = 0; var2 < var1; ++var2) {
         String providerImpl = var0[var2];

         try {
            provider = (Provider)Class.forName(providerImpl).getDeclaredConstructor().newInstance();
         } catch (Exception var5) {
            LOG.debug("Security Provider {} not found.", providerImpl);
         }

         if (provider != null) {
            LOG.debug("Using {} as Security Provider.", providerImpl);
            break;
         }
      }

      if (provider == null) {
         throw new RuntimeException("No security provider found. Looked for: " + Arrays.toString(SECURITY_PROVIDERS_IMPLS));
      }
   }
}
