package com.streamsets.lib.security.http;

public interface SSOConstants {
   String AUTHENTICATION_METHOD = "SS-SSO";
   String AUTHENTICATION_COOKIE_PREFIX = "SS-SSO-";
   String SESSION_COOKIE = "SS-SSO-SESSION";
   String REQUESTED_URL_COOKIE = "SS-SSO-REQUESTED-URL";
   String X_REST_CALL = "X-Requested-By";
   String X_USER_AUTH_TOKEN = "X-SS-User-Auth-Token";
   String X_APP_AUTH_TOKEN = "X-SS-App-Auth-Token";
   String X_APP_COMPONENT_ID = "X-SS-App-Component-Id";
   String X_APP_CONNECTION_TIMEOUT = "X-SS-CONNECTION-TIMEOUT";
   String USER_AUTH_TOKEN_PARAM = "ss-userAuthToken";
   String REQUESTED_URL_PARAM = "ss-requestedUrl";
   String REPEATED_REDIRECT_PARAM = "ss-repeated-redirect";
   String SERVICE_BASE_URL_ATTR = "baseHttpUrl";
   String SDC_COMPONENT_NAME = "SDC";
   String S4_ENABLED = "s4.enabled";
   boolean S4_ENABLED_DEFAULT = false;
   String S4_ASTER_URL = "s4.asterUrl";
   String S4_ASTER_URL_DEFAULT = "https://streamsets.dev:20000";
}
