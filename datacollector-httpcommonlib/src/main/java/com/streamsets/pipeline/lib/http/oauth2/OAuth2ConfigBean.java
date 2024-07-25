package com.streamsets.pipeline.lib.http.oauth2;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.http.AuthenticationFailureException;
import com.streamsets.pipeline.lib.http.Errors;
import com.streamsets.pipeline.lib.http.RequestEntityProcessingChooserValues;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import java.io.IOException;
import java.net.UnknownHostException;
import java.nio.channels.UnresolvedAddressException;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.ws.rs.NotFoundException;
import javax.ws.rs.ProcessingException;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.MultivaluedHashMap;
import javax.ws.rs.core.MultivaluedMap;
import javax.ws.rs.core.Response;
import org.apache.commons.lang3.StringUtils;
import org.glassfish.jersey.client.RequestEntityProcessing;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OAuth2ConfigBean {
   public static final String CONFIG_GROUP = "OAUTH2";
   public static final String ASSERTION_KEY = "assertion";
   private static final Logger LOG = LoggerFactory.getLogger(OAuth2ConfigBean.class);
   public static final String CLIENT_ID_KEY = "client_id";
   public static final String CLIENT_SECRET_KEY = "client_secret";
   public static final String GRANT_TYPE_KEY = "grant_type";
   public static final String CLIENT_CREDENTIALS_GRANT = "client_credentials";
   public static final String JWT_GRANT_TYPE = "urn:ietf:params:oauth:grant-type:jwt-bearer";
   public static final String RESOURCE_OWNER_KEY = "username";
   public static final String PASSWORD_KEY = "password";
   public static final String RESOURCE_OWNER_GRANT = "password";
   private static final String ACCESS_TOKEN_RFC = "access_token";
   private static final String ACCESS_TOKEN_SF = "accessToken";
   private static final String ACCESS_TOKEN_GOOGLE = "id_token";
   private static final String PREFIX = "conf.client.oauth2.";
   public static final String RSA = "RSA";
   private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Credentials Grant Type",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "useOAuth2^",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(OAuth2GrantTypesChooserValues.class)
   public OAuth2GrantTypes credentialsGrantType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Token URL",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "useOAuth2^",
      triggeredByValue = {"true"}
   )
   public String tokenUrl;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Client ID",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useOAuth2^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "authType^",
   triggeredByValues = {"NONE"}
), @Dependency(
   configName = "credentialsGrantType",
   triggeredByValues = {"CLIENT_CREDENTIALS"}
)}
   )
   public CredentialValue clientId = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Client Secret",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useOAuth2^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "authType^",
   triggeredByValues = {"NONE"}
), @Dependency(
   configName = "credentialsGrantType",
   triggeredByValues = {"CLIENT_CREDENTIALS"}
)}
   )
   public CredentialValue clientSecret = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Username",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useOAuth2^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "credentialsGrantType",
   triggeredByValues = {"RESOURCE_OWNER"}
)}
   )
   public CredentialValue username = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useOAuth2^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "credentialsGrantType",
   triggeredByValues = {"RESOURCE_OWNER"}
)}
   )
   public CredentialValue password = () -> {
      return "";
   };
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Client ID",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useOAuth2^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "credentialsGrantType",
   triggeredByValues = {"RESOURCE_OWNER"}
)}
   )
   public CredentialValue resourceOwnerClientId = () -> {
      return "";
   };
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Client Secret",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useOAuth2^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "credentialsGrantType",
   triggeredByValues = {"RESOURCE_OWNER"}
)}
   )
   public CredentialValue resourceOwnerClientSecret = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "JWT Signing Algorithm",
      description = "The algorithm to use for signing the JWT",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      defaultValue = "NONE",
      dependencies = {@Dependency(
   configName = "useOAuth2^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "credentialsGrantType",
   triggeredByValues = {"JWT"}
)}
   )
   @ValueChooserModel(SigningAlgorithmsChooserValues.class)
   public SigningAlgorithms algorithm;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "JWT Signing Key (Base64-encoded)",
      description = "Base64 encoded key for signing the JWT",
      displayPosition = 35,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependencies = {@Dependency(
   configName = "useOAuth2^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "credentialsGrantType",
   triggeredByValues = {"JWT"}
), @Dependency(
   configName = "algorithm",
   triggeredByValues = {"HS256", "HS384", "HS512", "RS256", "RS384", "RS512"}
)}
   )
   public CredentialValue key = () -> {
      return "";
   };
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "JWT Headers",
      description = "Headers to be used with JWT token request, represented as JSON",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      elDefs = {TimeEL.class, TimeNowEL.class},
      group = "#0",
      dependencies = {@Dependency(
   configName = "useOAuth2^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "credentialsGrantType",
   triggeredByValues = {"JWT"}
)},
      evaluation = Evaluation.EXPLICIT
   )
   public String jwtHeaders = "";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "JWT Claims",
      description = "Claims to be used with JWT token request, represented as JSON",
      displayPosition = 45,
      displayMode = DisplayMode.BASIC,
      elDefs = {TimeEL.class, TimeNowEL.class},
      group = "#0",
      dependencies = {@Dependency(
   configName = "useOAuth2^",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "credentialsGrantType",
   triggeredByValues = {"JWT"}
)},
      evaluation = Evaluation.EXPLICIT
   )
   public String jwtClaims = "";
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Request Transfer Encoding",
      defaultValue = "BUFFERED",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "useOAuth2^",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(RequestEntityProcessingChooserValues.class)
   public RequestEntityProcessing transferEncoding;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Use Custom Assertion",
      description = "Use custom assertion",
      defaultValue = "false",
      displayPosition = 75,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "useOAuth2^",
      triggeredByValue = {"true"}
   )
   public Boolean useCustomAssertion;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Assertion Key Type",
      description = "Type of custom assertion to use",
      defaultValue = "assertion",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "useCustomAssertion",
      triggeredByValue = {"true"}
   )
   public String assertionKeyType;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Additional Key-Value Pairs in Token Request Body",
      description = "Additional key-value pairs to be sent to the token URL while requesting a token",
      displayPosition = 85,
      displayMode = DisplayMode.BASIC,
      group = "#0",
      dependsOn = "useOAuth2^",
      triggeredByValue = {"true"}
   )
   @ListBeanModel
   public List additionalValues = new ArrayList();
   @VisibleForTesting
   OAuth2HeaderFilter filter;
   private ELVars elVars;
   private PrivateKey privateKey;
   private ELEval timeEvaluator;

   public void init(Stage.Context context, List issues, Client webClient) throws AuthenticationFailureException, IOException, StageException {
      if (this.credentialsGrantType == OAuth2GrantTypes.JWT) {
         this.prepareEL(context, issues);
         if (this.isRSA()) {
            this.privateKey = parseRSAKey(this.key.get(), context, issues);
         }
      }

      if (this.useCustomAssertion && this.assertionKeyType.isEmpty()) {
         issues.add(context.createConfigIssue("OAUTH2", "conf.client.oauth2.assertionKey", Errors.HTTP_39, new Object[0]));
      }

      if (issues.isEmpty()) {
         String accessToken = this.obtainAccessToken(webClient);
         if (!accessToken.isEmpty()) {
            String token = this.parseAccessToken(accessToken);
            if (token.isEmpty()) {
               issues.add(context.createConfigIssue("#0", "", Errors.HTTP_33, new Object[]{"access_token", "accessToken", "id_token"}));
            } else {
               this.filter = new OAuth2HeaderFilter(token);
               webClient.register(this.filter);
            }
         }
      }

   }

   private boolean isRSA() {
      return this.algorithm == SigningAlgorithms.RS256 || this.algorithm == SigningAlgorithms.RS384 || this.algorithm == SigningAlgorithms.RS512;
   }

   private boolean isHMAC() {
      return this.algorithm == SigningAlgorithms.HS256 || this.algorithm == SigningAlgorithms.HS384 || this.algorithm == SigningAlgorithms.HS512;
   }

   private void prepareEL(Stage.Context context, List issues) {
      try {
         String resolvedJwtClaims = this.jwtClaims;
         context.parseEL(resolvedJwtClaims);
         this.timeEvaluator = context.createELEval("jwtClaims");
         this.elVars = context.createELVars();
         TimeNowEL.setTimeNowInContext(this.elVars, new Date());
         TimeEL.setCalendarInContext(this.elVars, Calendar.getInstance());
         this.timeEvaluator.eval(this.elVars, resolvedJwtClaims, String.class);
         if (!this.jwtHeaders.isEmpty()) {
            String resolvedJwtTokenHeaders = this.jwtHeaders;
            context.parseEL(resolvedJwtTokenHeaders);
            ELEval headerEvaluator = context.createELEval("jwtTokenHeaders");
            headerEvaluator.eval(this.elVars, resolvedJwtTokenHeaders, String.class);
         }
      } catch (StageException var6) {
         LOG.warn("Invalid EL in JWT Claims", var6);
         issues.add(context.createConfigIssue("OAUTH2", "conf.client.oauth2.jwtClaims", Errors.HTTP_25, new Object[0]));
      }

   }

   private static PrivateKey parseRSAKey(String key, Stage.Context context, List issues) {
      String privKeyPEM = key.replace("-----BEGIN PRIVATE KEY-----\n", "");
      privKeyPEM = privKeyPEM.replace("-----END PRIVATE KEY-----", "");
      privKeyPEM = privKeyPEM.replace("\n", "");
      privKeyPEM = privKeyPEM.replace("\r", "");

      try {
         byte[] encoded = Base64.getDecoder().decode(privKeyPEM.getBytes());
         PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(encoded);
         KeyFactory kf = KeyFactory.getInstance("RSA");
         return kf.generatePrivate(keySpec);
      } catch (NoSuchAlgorithmException var7) {
         LOG.error(Utils.format("'{}' algorithm not available", new Object[]{"RSA"}), var7);
         issues.add(context.createConfigIssue("OAUTH2", "conf.client.oauth2.algorithm", Errors.HTTP_25, new Object[0]));
      } catch (InvalidKeySpecException var8) {
         LOG.error(Utils.format("'{}' algorithm not available", new Object[]{"RSA"}), var8);
         issues.add(context.createConfigIssue("OAUTH2", "conf.client.oauth2.key", Errors.HTTP_26, new Object[0]));
      } catch (IllegalArgumentException var9) {
         LOG.error("Invalid key", var9);
         issues.add(context.createConfigIssue("OAUTH2", "conf.client.oauth2.key", Errors.HTTP_27, new Object[]{var9.toString()}));
      }

      return null;
   }

   @VisibleForTesting
   String obtainAccessToken(Client webClient) throws AuthenticationFailureException, IOException, StageException {
      WebTarget tokenTarget = webClient.target(this.tokenUrl);
      Invocation.Builder builder = tokenTarget.request();
      Response response = this.sendRequest(builder);
      return this.processResponse(response);
   }

   private Response sendRequest(Invocation.Builder builder) throws IOException, StageException {
      try {
         Response response = builder.property("jersey.config.client.request.entity.processing", this.transferEncoding).header("Content-Type", "application/x-www-form-urlencoded; charset=utf-8").post(this.generateRequestEntity());
         return response;
      } catch (ProcessingException var4) {
         if (!(var4.getCause() instanceof UnresolvedAddressException) && !(var4.getCause() instanceof UnknownHostException)) {
            throw var4;
         } else {
            throw new NotFoundException(var4.getCause());
         }
      }
   }

   private String processResponse(Response response) throws AuthenticationFailureException {
      int status = response.getStatus();
      if (status == 404) {
         throw new NotFoundException();
      } else {
         boolean statusOk = status >= 200 && status < 300;
         if (!statusOk) {
            throw new AuthenticationFailureException(Utils.format("Authentication failed with error Code: {} and  error message: {}", new Object[]{status, response.readEntity(String.class)}));
         } else {
            return (String)response.readEntity(String.class);
         }
      }
   }

   @VisibleForTesting
   String parseAccessToken(String tokenJson) throws IOException {
      JsonNode node = OBJECT_MAPPER.reader().readTree(tokenJson);
      String answer = "";
      if (node.has("access_token")) {
         answer = node.findValue("access_token").asText();
      } else if (node.has("accessToken")) {
         answer = node.findValue("accessToken").asText();
      } else if (node.has("id_token")) {
         answer = node.findValue("id_token").asText();
      }

      return answer;
   }

   private Entity generateRequestEntity() throws IOException, StageException {
      MultivaluedMap requestValues = new MultivaluedHashMap();
      switch (this.credentialsGrantType) {
         case CLIENT_CREDENTIALS:
            this.insertClientCredentialsFields(requestValues);
            break;
         case RESOURCE_OWNER:
            this.insertResourceOwnerFields(requestValues);
            break;
         case JWT:
            this.insertJWTFields(requestValues);
      }

      Iterator var2 = this.additionalValues.iterator();

      while(var2.hasNext()) {
         BodyKeyValueBean additionalValue = (BodyKeyValueBean)var2.next();
         if (!StringUtils.isBlank(additionalValue.key)) {
            requestValues.put(additionalValue.key, Collections.singletonList(additionalValue.value.get()));
         }
      }

      return Entity.form(requestValues);
   }

   private void insertClientCredentialsFields(MultivaluedMap requestValues) throws StageException {
      if (this.clientId != null) {
         String resolvedClientId = this.clientId.get();
         if (!StringUtils.isEmpty(resolvedClientId)) {
            requestValues.put("client_id", Collections.singletonList(resolvedClientId));
            requestValues.put("client_secret", Collections.singletonList(this.clientSecret.get()));
         }
      }

      requestValues.put("grant_type", Collections.singletonList("client_credentials"));
   }

   private void insertResourceOwnerFields(MultivaluedMap requestValues) throws StageException {
      requestValues.put("username", Collections.singletonList(this.username.get()));
      requestValues.put("password", Collections.singletonList(this.password.get()));
      requestValues.put("grant_type", Collections.singletonList("password"));
      String resolvedResourceOwnerClientId = this.resourceOwnerClientId.get();
      String resolvedResourceOwnerClientSecret = this.resourceOwnerClientSecret.get();
      if (!StringUtils.isEmpty(resolvedResourceOwnerClientId)) {
         requestValues.put("client_id", Collections.singletonList(resolvedResourceOwnerClientId));
      }

      if (!StringUtils.isEmpty(resolvedResourceOwnerClientSecret)) {
         requestValues.put("client_secret", Collections.singletonList(resolvedResourceOwnerClientSecret));
      }

   }

   private void insertJWTFields(MultivaluedMap requestValues) throws IOException, StageException {
      String parsedJwtClaims;
      String parsedJwtHeaders;
      try {
         parsedJwtClaims = (String)this.timeEvaluator.eval(this.elVars, this.jwtClaims, String.class);
         parsedJwtHeaders = (String)this.timeEvaluator.eval(this.elVars, this.jwtHeaders, String.class);
      } catch (Exception var9) {
         throw new RuntimeException(var9);
      }

      Map claims = (Map)OBJECT_MAPPER.readValue(parsedJwtClaims, Map.class);
      JwtBuilder builder = Jwts.builder().setClaims(claims);
      Map headers = new HashMap(1);
      if (!parsedJwtHeaders.isEmpty()) {
         headers = (Map)OBJECT_MAPPER.readValue(parsedJwtHeaders, Map.class);
      }

      try {
         if (this.isRSA()) {
            builder.signWith(JWTUtils.getSignatureAlgorithm(this.algorithm), this.privateKey);
         } else if (this.isHMAC()) {
            builder.signWith(JWTUtils.getSignatureAlgorithm(this.algorithm), this.key.get());
         }

         ((Map)headers).put("typ", "JWT");
         builder = builder.setHeader((Map)headers);
         String base64EncodedJWT = builder.compact();
         requestValues.put("grant_type", Collections.singletonList("urn:ietf:params:oauth:grant-type:jwt-bearer"));
         requestValues.put(this.getAssertionKey(), Collections.singletonList(base64EncodedJWT));
      } catch (Exception var8) {
         throw new IOException(var8);
      }
   }

   private String getAssertionKey() {
      return this.useCustomAssertion ? this.assertionKeyType : "assertion";
   }

   public void reInit(Client webClient) throws AuthenticationFailureException, IOException, StageException {
      this.filter.setShouldInsertHeader(false);
      if (this.credentialsGrantType == OAuth2GrantTypes.JWT) {
         TimeNowEL.setTimeNowInContext(this.elVars, new Date());
         TimeEL.setCalendarInContext(this.elVars, Calendar.getInstance());
      }

      try {
         String newToken = this.obtainAccessToken(webClient);
         this.filter.setAuthToken(this.parseAccessToken(newToken));
      } finally {
         this.filter.setShouldInsertHeader(true);
      }

   }
}
