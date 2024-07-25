package com.streamsets.datacollector.http;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.Configuration.FileRef;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.security.auth.Subject;
import javax.security.auth.callback.Callback;
import javax.security.auth.callback.CallbackHandler;
import javax.security.auth.callback.NameCallback;
import javax.security.auth.callback.UnsupportedCallbackException;
import javax.security.auth.login.LoginException;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.jetty.jaas.callback.ObjectCallback;
import org.eclipse.jetty.jaas.spi.AbstractLoginModule;
import org.eclipse.jetty.jaas.spi.UserInfo;
import org.eclipse.jetty.util.security.Credential;
import org.ldaptive.BindConnectionInitializer;
import org.ldaptive.Connection;
import org.ldaptive.ConnectionConfig;
import org.ldaptive.DefaultConnectionFactory;
import org.ldaptive.LdapAttribute;
import org.ldaptive.LdapEntry;
import org.ldaptive.LdapException;
import org.ldaptive.ReturnAttributes;
import org.ldaptive.SearchOperation;
import org.ldaptive.SearchRequest;
import org.ldaptive.SearchResult;
import org.ldaptive.SearchScope;
import org.ldaptive.auth.AuthenticationRequest;
import org.ldaptive.auth.AuthenticationResponse;
import org.ldaptive.auth.Authenticator;
import org.ldaptive.auth.BindAuthenticationHandler;
import org.ldaptive.auth.SearchDnResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LdapLoginModule extends AbstractLoginModule {
   private static final Logger LOG = LoggerFactory.getLogger(LdapLoginModule.class);
   private String _hostname;
   private int _port;
   private String _bindDn;
   private String _bindPassword;
   private String _userObjectClass = "inetOrgPerson";
   private String _userRdnAttribute = "uid";
   private String _userIdAttribute = "cn";
   private String _userPasswordAttribute = "userPassword";
   private String _userBaseDn;
   private String _roleBaseDn;
   private String _roleObjectClass = "groupOfUniqueNames";
   private String _roleMemberAttribute = "uniqueMember";
   private String _roleNameAttribute = "roleName";
   private boolean _forceBindingLogin = false;
   private boolean _useLdaps = false;
   private boolean _useStarttls = false;
   private String _userFilter = "%s={user}";
   private String _roleFilter = "%s={dn})";
   private static final String filterFormat = "(&(objectClass=%s)%s)";
   private static final String DN = "{dn}";
   private static final String USER = "{user}";
   private ConnectionConfig connConfig;
   private Connection conn;

   public UserInfo getUserInfo(String username) throws Exception {
      LdapEntry entry = this.getEntryWithCredential(username);
      if (entry == null) {
         return null;
      } else {
         String pwdCredential = this.getUserCredential(entry);
         pwdCredential = convertCredentialLdapToJetty(pwdCredential);
         Credential credential = Credential.getCredential(pwdCredential);
         List roles = this.getUserRoles(username, entry.getDn());
         return new UserInfo(username, credential, roles);
      }
   }

   private LdapEntry getEntryWithCredential(String username) throws LdapException {
      if (!StringUtils.isBlank(this._userObjectClass) && !StringUtils.isBlank(this._userIdAttribute) && !StringUtils.isBlank(this._userBaseDn) && !StringUtils.isBlank(this._userPasswordAttribute)) {
         String userFilter = buildFilter(this._userFilter, this._userObjectClass, this._userIdAttribute);
         if (userFilter.contains("{user}")) {
            userFilter = userFilter.replace("{user}", username);
         }

         LOG.debug("Searching user using the filter {} on user baseDn {}", userFilter, this._userBaseDn);
         SearchRequest request = new SearchRequest(this._userBaseDn, userFilter, new String[]{this._userPasswordAttribute});
         request.setSearchScope(SearchScope.SUBTREE);
         request.setSizeLimit(1L);

         try {
            SearchOperation search = new SearchOperation(this.conn);
            SearchResult result = (SearchResult)search.execute(request).getResult();
            LdapEntry entry = result.getEntry();
            LOG.info("Found user?: {}", entry != null);
            return entry;
         } catch (LdapException var7) {
            LOG.error("{}", var7.toString(), var7);
            return null;
         }
      } else {
         LOG.error("Failed to get user because at least one of the following is null : [_userObjectClass, _userIdAttribute, _userBaseDn, _userPasswordAttribute ]");
         return null;
      }
   }

   public String getUserCredential(LdapEntry entry) {
      String credential = null;
      if (entry != null) {
         LdapAttribute attr = entry.getAttribute(this._userPasswordAttribute);
         if (attr == null) {
            LOG.error("Failed to receive user password from LDAP server. Possibly userPasswordAttribute is wrong");
            return null;
         }

         byte[] value = attr.getBinaryValue();
         credential = new String(value, StandardCharsets.UTF_8);
      }

      return credential;
   }

   private List getUserRoles(String username, String userDn) {
      List roleList = new ArrayList();
      if (!StringUtils.isBlank(this._roleBaseDn) && !StringUtils.isBlank(this._roleObjectClass) && !StringUtils.isBlank(this._roleNameAttribute) && !StringUtils.isBlank(this._roleMemberAttribute)) {
         String roleFilter = buildFilter(this._roleFilter, this._roleObjectClass, this._roleMemberAttribute);
         if (this._roleFilter.contains("{dn}")) {
            userDn = userDn.replace("\\", "\\\\\\");
            roleFilter = roleFilter.replace("{dn}", userDn);
         } else {
            if (!this._roleFilter.contains("{user}")) {
               LOG.error("roleFilter contains invalid filter. Check the roleFilter option");
               return roleList;
            }

            roleFilter = roleFilter.replace("{user}", username);
         }

         LOG.debug("Searching roles using the filter {} on role baseDn {}", roleFilter, this._roleBaseDn);
         SearchRequest request = new SearchRequest(this._roleBaseDn, roleFilter, new String[]{this._roleNameAttribute});
         request.setSearchScope(SearchScope.SUBTREE);

         try {
            SearchOperation search = new SearchOperation(this.conn);
            SearchResult result = (SearchResult)search.execute(request).getResult();
            Collection entries = result.getEntries();
            LOG.info("Found roles?: {}", entries != null && !entries.isEmpty());
            if (entries != null) {
               Iterator var9 = entries.iterator();

               while(var9.hasNext()) {
                  LdapEntry entry = (LdapEntry)var9.next();
                  roleList.add(entry.getAttribute().getStringValue());
               }
            }
         } catch (LdapException var11) {
            LOG.error(var11.getMessage(), var11);
         }

         LOG.info("Found roles: {}", roleList);
         return roleList;
      } else {
         LOG.debug("Failed to get roles because at least one of the following is null : [_roleBaseDn, _roleObjectClass, _roleNameAttribute, _roleMemberAttribute ]");
         return roleList;
      }
   }

   @VisibleForTesting
   static String buildFilter(String attrFilter, String objClass, String attrName) {
      if (!attrFilter.startsWith("(")) {
         attrFilter = "(" + attrFilter;
      }

      if (!attrFilter.endsWith(")")) {
         attrFilter = attrFilter + ")";
      }

      return String.format("(&(objectClass=%s)%s)", objClass, String.format(attrFilter, attrName));
   }

   public boolean login() throws LoginException {
      try {
         if (this.getCallbackHandler() == null) {
            throw new LoginException("No callback handler");
         }

         if (this.conn == null) {
            return false;
         }

         Callback[] callbacks = this.configureCallbacks();
         this.getCallbackHandler().handle(callbacks);
         String webUserName = ((NameCallback)callbacks[0]).getName();
         Object webCredential = ((ObjectCallback)callbacks[1]).getObject();
         if (webUserName != null && webCredential != null) {
            if (webCredential instanceof String && ((String)webCredential).isEmpty()) {
               LOG.info("Ignoring login request for user {} as the password is empty.", webUserName);
               this.setAuthenticated(false);
               return this.isAuthenticated();
            }

            if (this._forceBindingLogin) {
               return this.bindingLogin(webUserName, webCredential);
            }

            UserInfo userInfo = this.getUserInfo(webUserName);
            if (userInfo == null) {
               this.setAuthenticated(false);
               return false;
            }

            AbstractLoginModule.JAASUserInfo jaasUserInfo = new AbstractLoginModule.JAASUserInfo(userInfo);
            jaasUserInfo.fetchRoles();
            this.setCurrentUser(jaasUserInfo);
            if (webCredential instanceof String) {
               return this.credentialLogin(Credential.getCredential((String)webCredential));
            }

            return this.credentialLogin(webCredential);
         }

         this.setAuthenticated(false);
         return this.isAuthenticated();
      } catch (UnsupportedCallbackException var6) {
         throw new LoginException("Error obtaining callback information.");
      } catch (IOException var7) {
         LOG.error("IO Error performing login", var7);
      } catch (Exception var8) {
         LOG.error("IO Error performing login", var8);
      }

      return false;
   }

   protected boolean credentialLogin(Object webCredential) throws LoginException {
      boolean credResult = this.getCurrentUser().checkCredential(webCredential);
      this.setAuthenticated(credResult);
      if (!credResult) {
         LOG.warn("Authentication failed - Possibly the user password is wrong");
      }

      return this.isAuthenticated();
   }

   public boolean bindingLogin(String username, Object password) throws Exception {
      if (!StringUtils.isBlank(this._userObjectClass) && !StringUtils.isBlank(this._userIdAttribute) && !StringUtils.isBlank(this._userBaseDn)) {
         LdapEntry userEntry = this.authenticate(username, password);
         if (userEntry == null) {
            return false;
         } else {
            String userDn = userEntry.getDn();
            if (userDn == null) {
               LOG.error("userDn is found null for the user {}", username);
               return false;
            } else {
               List roles = this.getUserRoles(username, userDn);
               UserInfo userInfo = new UserInfo(username, Credential.getCredential(""), roles);
               AbstractLoginModule.JAASUserInfo jaasUserInfo = new AbstractLoginModule.JAASUserInfo(userInfo);
               jaasUserInfo.fetchRoles();
               this.setCurrentUser(jaasUserInfo);
               this.setAuthenticated(true);
               return true;
            }
         }
      } else {
         LOG.error("Failed to get user because at least one of the following is null : [_userObjectClass, _userIdAttribute, _userBaseDn ]");
         return false;
      }
   }

   private LdapEntry authenticate(String username, Object password) {
      try {
         SearchDnResolver dnResolver = new SearchDnResolver(new DefaultConnectionFactory(this.connConfig));
         dnResolver.setBaseDn(this._userBaseDn);
         dnResolver.setSubtreeSearch(true);
         String userFilter = buildFilter(this._userFilter, this._userObjectClass, this._userIdAttribute);
         LOG.debug("Searching a user with filter {} where user is {}", userFilter, username);
         dnResolver.setUserFilter(userFilter);
         BindAuthenticationHandler authHandler = new BindAuthenticationHandler(new DefaultConnectionFactory(this.connConfig));
         Authenticator auth = new Authenticator(dnResolver, authHandler);
         AuthenticationRequest authRequest = new AuthenticationRequest();
         authRequest.setUser(username);
         if (password instanceof char[]) {
            authRequest.setCredential(new org.ldaptive.Credential(new String((char[])password)));
         } else {
            if (!(password instanceof String)) {
               LOG.error("Unexpected type for password '{}'", password != null ? password.getClass() : "NULL");
               return null;
            }

            authRequest.setCredential(new org.ldaptive.Credential((String)password));
         }

         String[] userRoleAttribute = ReturnAttributes.ALL.value();
         authRequest.setReturnAttributes(userRoleAttribute);
         LOG.debug("Retrieved authenticator from factory: {}", auth);
         LOG.debug("Retrieved authentication request from factory: {}", authRequest);
         AuthenticationResponse response = auth.authenticate(authRequest);
         LOG.info("Found user?: {}", response.getResult());
         if ((Boolean)response.getResult()) {
            LdapEntry entry = response.getLdapEntry();
            return entry;
         }

         LOG.error("Result code: {} - {}", response.getResultCode(), response.getMessage());
      } catch (LdapException var11) {
         LOG.warn(var11.getMessage());
      }

      return null;
   }

   public void initialize(Subject subject, CallbackHandler callbackHandler, Map sharedState, Map options) {
      super.initialize(subject, callbackHandler, sharedState, options);
      LOG.debug("Initializing Ldap configuration");
      this._hostname = (String)options.get("hostname");
      this._port = Integer.parseInt((String)options.get("port"));
      this._bindDn = (String)options.get("bindDn");
      this._bindPassword = (String)options.get("bindPassword");
      this._userBaseDn = (String)options.get("userBaseDn");
      this._roleBaseDn = (String)options.get("roleBaseDn");
      if (options.containsKey("forceBindingLogin")) {
         this._forceBindingLogin = Boolean.parseBoolean((String)options.get("forceBindingLogin"));
      }

      if (options.containsKey("useLdaps")) {
         this._useLdaps = Boolean.parseBoolean((String)options.get("useLdaps"));
      }

      if (options.containsKey("useStartTLS")) {
         this._useStarttls = Boolean.parseBoolean((String)options.get("useStartTLS"));
      }

      this._userObjectClass = this.getOption(options, "userObjectClass", this._userObjectClass);
      this._userRdnAttribute = this.getOption(options, "userRdnAttribute", this._userRdnAttribute);
      this._userIdAttribute = this.getOption(options, "userIdAttribute", this._userIdAttribute);
      this._userPasswordAttribute = this.getOption(options, "userPasswordAttribute", this._userPasswordAttribute);
      this._roleObjectClass = this.getOption(options, "roleObjectClass", this._roleObjectClass);
      this._roleMemberAttribute = this.getOption(options, "roleMemberAttribute", this._roleMemberAttribute);
      this._roleNameAttribute = this.getOption(options, "roleNameAttribute", this._roleNameAttribute);
      this._userFilter = this.getOption(options, "userFilter", this._userFilter);
      this._roleFilter = this.getOption(options, "roleFilter", this._roleFilter);
      if (FileRef.isValueMyRef(this._bindPassword)) {
         Configuration.FileRef fileRef = new Configuration.FileRef(this._bindPassword);
         this._bindPassword = fileRef.getValue();
         if (this._bindPassword != null) {
            this._bindPassword = this._bindPassword.trim();
         }
      }

      String ldapUrl;
      if (this._useStarttls) {
         ldapUrl = String.format("ldap://%s:%s", this._hostname, this._port);
      } else {
         ldapUrl = String.format("%s://%s:%s", this._useLdaps ? "ldaps" : "ldap", this._hostname, this._port);
      }

      LOG.info("Accessing LDAP Server: {} startTLS: {}", ldapUrl, this._useStarttls);
      this.connConfig = new ConnectionConfig(ldapUrl);
      this.connConfig.setUseStartTLS(this._useStarttls);
      this.connConfig.setConnectionInitializer(new BindConnectionInitializer(this._bindDn, new org.ldaptive.Credential(this._bindPassword)));
      this.conn = DefaultConnectionFactory.getConnection(this.connConfig);

      try {
         this.conn.open();
      } catch (LdapException var7) {
         LOG.error("Failed to establish connection to the LDAP server {}.", ldapUrl, var7);
      }

   }

   public boolean commit() throws LoginException {
      if (this.conn != null && this.conn.isOpen()) {
         this.conn.close();
      }

      return super.commit();
   }

   public boolean abort() throws LoginException {
      if (this.conn != null && this.conn.isOpen()) {
         this.conn.close();
      }

      return super.abort();
   }

   private String getOption(Map options, String key, String defaultValue) {
      Object value = options.get(key);
      return value == null ? defaultValue : (String)value;
   }

   public static String convertCredentialLdapToJetty(String encryptedPassword) {
      if (encryptedPassword == null) {
         return encryptedPassword;
      } else if ("{MD5}".startsWith(encryptedPassword.toUpperCase(Locale.ENGLISH))) {
         return "MD5:" + encryptedPassword.substring("{MD5}".length(), encryptedPassword.length());
      } else {
         return "{CRYPT}".startsWith(encryptedPassword.toUpperCase(Locale.ENGLISH)) ? "CRYPT:" + encryptedPassword.substring("{CRYPT}".length(), encryptedPassword.length()) : encryptedPassword;
      }
   }
}
