package com.streamsets.lib.security.http;

import com.auth0.jwt.JWT;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.streamsets.pipeline.api.impl.Utils;
import org.apache.commons.codec.binary.Base64;

public abstract class TokenInfo {
   public static final String VERSION_CLAIM = "v";
   public static final String ORG_CLAIM = "o";
   public static final String SECRET_CLAIM = "s";

   public abstract int getVersion();

   public abstract String getInstance();

   public abstract String getId();

   public abstract String getSecret();

   public long getExpires() {
      return -1L;
   }

   public String getOrg() {
      return null;
   }

   public static TokenInfo parseToken(String tokenStr) {
      return tokenStr.indexOf(":") > -1 ? parseLegacyToken(tokenStr) : parseJwtToken(tokenStr);
   }

   static TokenInfo parseLegacyToken(String tokenStr) {
      final String instanceId = getInstanceIdFromFullAuthToken(tokenStr);
      final String id = getIdFromFullAuthToken(tokenStr);
      final String secret = getSecretFromFullAuthToken(tokenStr);
      return instanceId != null && id != null ? new TokenInfo() {
         public int getVersion() {
            return 0;
         }

         public String getInstance() {
            return instanceId;
         }

         public String getId() {
            return id;
         }

         public String getSecret() {
            return secret;
         }
      } : null;
   }

   static TokenInfo parseJwtToken(String tokenStr) {
      try {
         final DecodedJWT token = JWT.decode(tokenStr);
         Utils.checkNotNull(token.getClaim("v"), "v claim");
         Utils.checkNotNull(token.getIssuer(), "issuer");
         Utils.checkNotNull(token.getId(), "id");
         Utils.checkNotNull(token.getClaim("o"), "o claim");
         Utils.checkNotNull(token.getClaim("s"), "s claim");
         return new TokenInfo() {
            public int getVersion() {
               return token.getClaim("v").asInt();
            }

            public String getInstance() {
               return token.getIssuer();
            }

            public String getId() {
               return token.getId();
            }

            public String getSecret() {
               return token.getClaim("s").asString();
            }

            public String getOrg() {
               return token.getClaim("o").asString();
            }
         };
      } catch (Exception var2) {
         return null;
      }
   }

   static String getInstanceIdFromFullAuthToken(String token) {
      String instanceId = "";
      int idx = token.indexOf("|");
      if (idx > -1) {
         instanceId = token.substring(0, idx);
      }

      return instanceId;
   }

   static String getTokenWithoutInstanceId(String token) {
      int idx = token.indexOf("|");
      if (idx > -1) {
         token = token.substring(idx + 1);
      }

      return token;
   }

   static String getPart(String str, int idx) {
      String part = null;
      if (str != null) {
         String[] parts = str.split(":");
         if (parts.length == 2) {
            part = parts[idx];
         }
      }

      return part == null ? null : new String(Base64.decodeBase64(part));
   }

   static String getIdFromFullAuthToken(String token) {
      return getPart(getTokenWithoutInstanceId(token), 0);
   }

   static String getSecretFromFullAuthToken(String token) {
      return getPart(getTokenWithoutInstanceId(token), 1);
   }
}
